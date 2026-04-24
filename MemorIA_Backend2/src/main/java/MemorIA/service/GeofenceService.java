package MemorIA.service;

import MemorIA.client.UserClient;
import MemorIA.dto.UserSummaryDTO;
import MemorIA.entity.Traitements.AlertPatient;
import MemorIA.entity.Traitements.TraitementAffectation;
import MemorIA.entity.Traitements.Traitements;
import MemorIA.entity.Traitements.ZoneAutorisee;
import MemorIA.repository.AlertPatientRepository;
import MemorIA.repository.AuthorizedZoneRepository;
import MemorIA.repository.TraitementAffectationRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class GeofenceService {

    @Autowired
    private AuthorizedZoneRepository zoneRepository;

    @Autowired
    private TraitementAffectationRepository affectationRepository;

    @Autowired
    private AlertPatientRepository alertPatientRepository;

    @Autowired
    private TwilioService twilioService;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private UserClient userClient;

    @Value("${twilio.phone-number}")
    private String emergencyPhoneNumber;

    private final ConcurrentHashMap<Long, LocalDateTime> lastAlertSent = new ConcurrentHashMap<>();
    private static final int ALERT_COOLDOWN_MINUTES = 5;

    public void checkGeofence(double lat, double lon, Traitements traitement) {
        if (traitement == null) return;

        Long traitementId = traitement.getIdTraitement();

        List<ZoneAutorisee> zones = zoneRepository.findByTraitementsIdTraitementAndActifTrue(traitementId);
        if (zones.isEmpty()) {
            System.out.println("[GeofenceService] Aucune zone autorisée pour traitement " + traitementId);
            return;
        }

        boolean insideAnyZone = false;
        for (ZoneAutorisee zone : zones) {
            double distance = haversine(lat, lon, zone.getLatitude(), zone.getLongitude());
            if (distance <= zone.getRayon()) {
                insideAnyZone = true;
                break;
            }
        }

        if (insideAnyZone) {
            System.out.println("[GeofenceService] ✓ Patient à l'intérieur d'une zone autorisée");
            return;
        }

        System.out.println("[GeofenceService] ⚠️  PATIENT HORS ZONE DÉTECTÉ!");

        LocalDateTime lastAlert = lastAlertSent.get(traitementId);
        if (lastAlert != null && lastAlert.plusMinutes(ALERT_COOLDOWN_MINUTES).isAfter(LocalDateTime.now())) {
            System.out.println("[GeofenceService] Alerte en cooldown (dernière alerte il y a < 5 min)");
            return;
        }

        List<TraitementAffectation> affectations = affectationRepository.findByTraitementsIdTraitement(traitementId);

        Long patientId = null;
        Long accompagnantId = null;
        for (TraitementAffectation aff : affectations) {
            if (aff.getPatientUserId() != null) {
                patientId = aff.getPatientUserId();
                accompagnantId = aff.getAccompagnantUserId();
                break;
            }
        }

        UserSummaryDTO patient = patientId != null ? userClient.findById(patientId).orElse(null) : null;
        UserSummaryDTO accompagnant = accompagnantId != null ? userClient.findById(accompagnantId).orElse(null) : null;

        String patientName = (patient != null)
                ? patient.prenom() + " " + patient.nom()
                : "Patient Inconnu";

        String accompanantName = (accompagnant != null)
                ? accompagnant.prenom() + " " + accompagnant.nom()
                : "Responsable";

        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
        String coordinates = String.format("%.6f°N, %.6f°E", lat, lon);

        String alertMessage = "🚨 ALERTE MEMORIA - PATIENT HORS ZONE 🚨\n\n"
                + "Patient: " + patientName + "\n"
                + "Heure: " + timestamp + "\n"
                + "Position: " + coordinates + "\n"
                + "État: CRITIQUE - Dépassement de zone de sécurité!\n"
                + "Action: Intervention immédiate requise.\n"
                + "Signalé par: MemorIA";

        AlertPatient alert = new AlertPatient();
        alert.setAlert(alertMessage);
        alert.setTraitements(traitement);
        alertPatientRepository.save(alert);

        System.out.println("[GeofenceService] ✓ ALERTE enregistrée en DB (ID: " + alert.getIdAlerte() + ")");

        lastAlertSent.put(traitementId, LocalDateTime.now());

        String phoneNumber;
        if (accompagnant != null && isValidPhoneNumber(accompagnant.telephone())) {
            phoneNumber = accompagnant.telephone();
            System.out.println("[GeofenceService] SMS destiné à: " + accompanantName + " (" + phoneNumber + ")");
        } else {
            phoneNumber = emergencyPhoneNumber;
            System.out.println("[GeofenceService] ⚠️  Accompagnant introuvable - SMS au numéro d'urgence: " + phoneNumber);
        }

        try {
            twilioService.sendSms(phoneNumber, alertMessage);
            System.out.println("[GeofenceService] ✓ SMS envoyé avec succès à: " + phoneNumber);
        } catch (Exception e) {
            System.err.println("[GeofenceService] ❌ Erreur lors de l'envoi SMS: " + e.getMessage());
        }

        try {
            twilioService.makeCall(phoneNumber, patientName);
            System.out.println("[GeofenceService] ✓ Appel vocal lancé vers: " + phoneNumber);
        } catch (Exception e) {
            System.err.println("[GeofenceService] ❌ Erreur lors de l'appel: " + e.getMessage());
        }

        if (notificationService != null) {
            notificationService.sendRealTimeAlert(alert, phoneNumber, accompanantName);
            System.out.println("[GeofenceService] ✓ Notification WebSocket envoyée");
        }

        System.out.println("[GeofenceService] ✓ Processus d'alerte terminé avec succès");
    }

    private boolean isValidPhoneNumber(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.trim().isEmpty()) {
            return false;
        }
        return phoneNumber.matches("^\\+?[1-9]\\d{8,14}$");
    }

    private double haversine(double lat1, double lon1, double lat2, double lon2) {
        final double R = 6371000;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double dist = R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return Math.round(dist * 10.0) / 10.0;
    }
}

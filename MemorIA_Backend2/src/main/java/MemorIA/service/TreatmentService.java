package MemorIA.service;

import MemorIA.client.UserClient;
import MemorIA.dto.PatientNameDto;
import MemorIA.dto.UserSummaryDTO;
import MemorIA.entity.Traitements.Disponibilite;
import MemorIA.entity.Traitements.StatutAffectation;
import MemorIA.entity.Traitements.TraitementAffectation;
import MemorIA.entity.Traitements.Traitements;
import MemorIA.entity.role.StatutDisponibilite;
import MemorIA.repository.DisponibiliteRepository;
import MemorIA.repository.TraitementAffectationRepository;
import MemorIA.repository.TreatmentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class TreatmentService {

    @Autowired
    private TreatmentRepository treatmentRepository;

    @Autowired
    private TraitementAffectationRepository traitementAffectationRepository;

    @Autowired
    private DisponibiliteRepository disponibiliteRepository;

    @Autowired
    private UserClient userClient;

    public TraitementAffectation createTreatmentForPatient(
            Long treatmentId,
            Long patientUserId,
            Long accompagnantUserId,
            LocalDateTime dateFinPrevue,
            String notes) {

        Traitements savedTreatment = treatmentRepository.findById(treatmentId)
                .orElseThrow(() -> new IllegalArgumentException("Treatment not found: " + treatmentId));

        TraitementAffectation affectation = new TraitementAffectation();
        affectation.setTraitements(savedTreatment);
        affectation.setPatientUserId(patientUserId);
        affectation.setAccompagnantUserId(accompagnantUserId);
        affectation.setDateAffectation(LocalDateTime.now());
        affectation.setDateFinPrevue(dateFinPrevue);
        affectation.setStatut(StatutAffectation.EN_COURS);
        affectation.setNotes(notes);

        TraitementAffectation savedAffectation = traitementAffectationRepository.save(affectation);

        if (accompagnantUserId != null) {
            List<Disponibilite> libresDisponibilites = disponibiliteRepository
                    .findByUserIdAndStatut(accompagnantUserId, StatutDisponibilite.LIBRE);

            for (Disponibilite dispo : libresDisponibilites) {
                dispo.setStatut(StatutDisponibilite.RESERVE);
                dispo.setPatientId(patientUserId);
                disponibiliteRepository.save(dispo);
            }
            System.out.println("[TreatmentService] " + libresDisponibilites.size()
                    + " disponibilités de l'accompagnant " + accompagnantUserId
                    + " passées de LIBRE à RESERVE pour le patient " + patientUserId);
        }

        return savedAffectation;
    }

    public List<TraitementAffectation> getTreatmentsByPatient(Long patientUserId) {
        return traitementAffectationRepository.findByPatientUserId(patientUserId);
    }

    public List<TraitementAffectation> getTreatmentsByAccompagnant(Long accompagnantUserId) {
        return traitementAffectationRepository.findByAccompagnantUserId(accompagnantUserId);
    }

    public List<TraitementAffectation> getTreatmentsByPatientAndAccompagnant(Long patientUserId, Long accompagnantUserId) {
        return traitementAffectationRepository.findByAccompagnantUserIdAndPatientUserId(accompagnantUserId, patientUserId);
    }

    public List<Traitements> getAllTreatments() {
        return treatmentRepository.findAll();
    }

    public Optional<Traitements> getTreatmentById(Long id) {
        return treatmentRepository.findById(id);
    }

    public Traitements createTreatment(Traitements treatment) {
        return treatmentRepository.save(treatment);
    }

    public Traitements updateTreatment(Long id, Traitements treatmentDetails) {
        return treatmentRepository.findById(id).map(treatment -> {
            treatment.setTitre(treatmentDetails.getTitre());
            treatment.setAlerteActive(treatmentDetails.getAlerteActive());
            treatment.setTypeAlerte(treatmentDetails.getTypeAlerte());
            treatment.setDateCreation(treatmentDetails.getDateCreation());
            return treatmentRepository.save(treatment);
        }).orElse(null);
    }

    public TraitementAffectation updateAffectationStatus(Long affectationId, StatutAffectation statut) {
        return traitementAffectationRepository.findById(affectationId).map(affectation -> {
            affectation.setStatut(statut);
            TraitementAffectation updated = traitementAffectationRepository.save(affectation);

            Long accompagnantId = affectation.getAccompagnantUserId();
            if (accompagnantId != null && (statut == StatutAffectation.TERMINE || statut == StatutAffectation.ANNULE)) {
                List<Disponibilite> reserveesDisponibilites = disponibiliteRepository
                        .findByUserIdAndStatut(accompagnantId, StatutDisponibilite.RESERVE);

                for (Disponibilite dispo : reserveesDisponibilites) {
                    dispo.setStatut(StatutDisponibilite.LIBRE);
                    dispo.setPatientId(null);
                    disponibiliteRepository.save(dispo);
                }
                System.out.println("[TreatmentService] " + reserveesDisponibilites.size()
                        + " disponibilités de l'accompagnant " + accompagnantId
                        + " passées de RESERVE à LIBRE (traitement " + statut + ")");
            }

            return updated;
        }).orElse(null);
    }

    public List<Traitements> getActiveTreatments() {
        return treatmentRepository.findByAlerteActiveTrue();
    }

    public Optional<Traitements> getTreatmentByTitle(String titre) {
        return treatmentRepository.findByTitre(titre);
    }

    public List<Traitements> getTreatmentsByAlertType(String typeAlerte) {
        return treatmentRepository.findByTypeAlerte(typeAlerte);
    }

    public List<PatientNameDto> getPatientsNamesForAccompagnant(Long accompagnantUserId) {
        List<TraitementAffectation> affectations = traitementAffectationRepository
                .findByAccompagnantUserId(accompagnantUserId);

        return affectations.stream()
                .map(aff -> {
                    Long pid = aff.getPatientUserId();
                    UserSummaryDTO u = userClient.findById(pid).orElse(null);
                    if (u == null) {
                        return new PatientNameDto(pid, null, null, null, null);
                    }
                    return new PatientNameDto(u.id(), u.prenom(), u.nom(), u.telephone(), u.email());
                })
                .toList();
    }

    public void deleteAffectation(Long affectationId) {
        Optional<TraitementAffectation> affectation = traitementAffectationRepository.findById(affectationId);
        if (affectation.isPresent()) {
            Long accompagnantId = affectation.get().getAccompagnantUserId();
            traitementAffectationRepository.deleteById(affectationId);

            if (accompagnantId != null) {
                List<Disponibilite> reserveesDisponibilites = disponibiliteRepository
                        .findByUserIdAndStatut(accompagnantId, StatutDisponibilite.RESERVE);

                for (Disponibilite dispo : reserveesDisponibilites) {
                    dispo.setStatut(StatutDisponibilite.LIBRE);
                    dispo.setPatientId(null);
                    disponibiliteRepository.save(dispo);
                }
                System.out.println("[TreatmentService] " + reserveesDisponibilites.size()
                        + " disponibilités de l'accompagnant " + accompagnantId
                        + " libérées (affectation supprimée)");
            }
        }
    }

    public void deleteTreatment(Long id) {
        treatmentRepository.deleteById(id);
    }
}

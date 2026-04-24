package MemorIA.dto;

import MemorIA.entity.Traitements.Disponibilite;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DisponibiliteResponseDto {

    private Long id;
    private String date;
    private String heureDebut;
    private String heureFin;
    private String statut;
    private PatientInfo patient;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PatientInfo {
        private Long id;
        private String nom;
        private String prenom;
    }

    public static DisponibiliteResponseDto fromEntity(Disponibilite d) {
        return fromEntity(d, null);
    }

    public static DisponibiliteResponseDto fromEntity(Disponibilite d, UserSummaryDTO patient) {
        DisponibiliteResponseDto dto = new DisponibiliteResponseDto();
        dto.setId(d.getIdDisponibilite());
        dto.setDate(d.getDate().toString());
        dto.setHeureDebut(d.getHeureDebut().toString());
        dto.setHeureFin(d.getHeureFin().toString());
        dto.setStatut(d.getStatut().name());
        if (d.getPatientId() != null) {
            if (patient != null) {
                dto.setPatient(new PatientInfo(patient.id(), patient.nom(), patient.prenom()));
            } else {
                dto.setPatient(new PatientInfo(d.getPatientId(), null, null));
            }
        }
        return dto;
    }
}

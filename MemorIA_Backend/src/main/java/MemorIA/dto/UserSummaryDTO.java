package MemorIA.dto;

public record UserSummaryDTO(
        Long id,
        String email,
        String nom,
        String prenom,
        String telephone,
        String role,
        Boolean actif,
        Boolean profileCompleted
) {}

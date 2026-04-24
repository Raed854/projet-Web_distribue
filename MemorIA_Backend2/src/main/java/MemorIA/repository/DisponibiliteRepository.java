package MemorIA.repository;

import MemorIA.entity.Traitements.Disponibilite;
import MemorIA.entity.role.StatutDisponibilite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface DisponibiliteRepository extends JpaRepository<Disponibilite, Long> {

    List<Disponibilite> findByUserId(Long userId);

    List<Disponibilite> findByUserIdAndDate(Long userId, LocalDate date);

    List<Disponibilite> findByUserIdAndStatut(Long userId, StatutDisponibilite statut);

    List<Disponibilite> findByUserIdAndDateAndStatut(Long userId, LocalDate date, StatutDisponibilite statut);

    List<Disponibilite> findByStatut(StatutDisponibilite statut);
}

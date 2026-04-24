package MemorIA.repository;

import MemorIA.entity.Abonnement;
import MemorIA.entity.StatutAbonnement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AbonnementRepository extends JpaRepository<Abonnement, Long> {

    List<Abonnement> findByAccompagnantIdAndStatut(Long accompagnantId, StatutAbonnement statut);

    List<Abonnement> findAllByOrderByDateDebutDesc();

    List<Abonnement> findByAccompagnantIdOrderByDateDebutDesc(Long accompagnantId);
}

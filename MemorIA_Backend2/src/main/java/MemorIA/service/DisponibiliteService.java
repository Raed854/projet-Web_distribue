package MemorIA.service;

import MemorIA.entity.Traitements.Disponibilite;
import MemorIA.entity.role.StatutDisponibilite;
import MemorIA.repository.DisponibiliteRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
public class DisponibiliteService {

    @Autowired
    private DisponibiliteRepository disponibiliteRepository;

    public List<Disponibilite> getAllDisponibilites() {
        return disponibiliteRepository.findAll();
    }

    public Disponibilite createDisponibilite(Disponibilite disponibilite) {
        if (disponibilite.getUserId() == null) {
            throw new IllegalArgumentException("userId is required");
        }
        return disponibiliteRepository.save(disponibilite);
    }

    public Optional<Disponibilite> getDisponibiliteById(Long id) {
        return disponibiliteRepository.findById(id);
    }

    public Disponibilite updateDisponibilite(Long id, Disponibilite disponibiliteDetails) {
        Optional<Disponibilite> disponibilite = disponibiliteRepository.findById(id);
        if (disponibilite.isPresent()) {
            Disponibilite d = disponibilite.get();
            if (disponibiliteDetails.getDate() != null) {
                d.setDate(disponibiliteDetails.getDate());
            }
            if (disponibiliteDetails.getHeureDebut() != null) {
                d.setHeureDebut(disponibiliteDetails.getHeureDebut());
            }
            if (disponibiliteDetails.getHeureFin() != null) {
                d.setHeureFin(disponibiliteDetails.getHeureFin());
            }
            if (disponibiliteDetails.getStatut() != null) {
                d.setStatut(disponibiliteDetails.getStatut());
            }
            return disponibiliteRepository.save(d);
        }
        throw new RuntimeException("Disponibilite not found");
    }

    public void deleteDisponibilite(Long id) {
        disponibiliteRepository.deleteById(id);
    }

    public List<Disponibilite> getDisponibilitesByUserId(Long userId) {
        return disponibiliteRepository.findByUserId(userId);
    }

    public List<Disponibilite> getDisponibilitesByUserIdAndDate(Long userId, LocalDate date) {
        return disponibiliteRepository.findByUserIdAndDate(userId, date);
    }

    public List<Disponibilite> getDisponibiliteLibresParUser(Long userId) {
        return disponibiliteRepository.findByUserIdAndStatut(userId, StatutDisponibilite.LIBRE);
    }

    public List<Disponibilite> getDisponibiliteLibresParUserAndDate(Long userId, LocalDate date) {
        return disponibiliteRepository.findByUserIdAndDateAndStatut(userId, date, StatutDisponibilite.LIBRE);
    }

    public List<Disponibilite> getDisponibilitesByStatut(StatutDisponibilite statut) {
        return disponibiliteRepository.findByStatut(statut);
    }

    public Disponibilite reserverDisponibilite(Long id) {
        Optional<Disponibilite> disponibilite = disponibiliteRepository.findById(id);
        if (disponibilite.isPresent()) {
            Disponibilite d = disponibilite.get();
            d.setStatut(StatutDisponibilite.RESERVE);
            return disponibiliteRepository.save(d);
        }
        throw new RuntimeException("Disponibilite not found");
    }

    public Disponibilite libererDisponibilite(Long id) {
        Optional<Disponibilite> disponibilite = disponibiliteRepository.findById(id);
        if (disponibilite.isPresent()) {
            Disponibilite d = disponibilite.get();
            d.setStatut(StatutDisponibilite.LIBRE);
            return disponibiliteRepository.save(d);
        }
        throw new RuntimeException("Disponibilite not found");
    }
}

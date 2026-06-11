package com.simplilearn.capstone2.service;

import com.simplilearn.capstone2.dao.SalleDao;
import com.simplilearn.capstone2.entity.Salle;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SalleService {

    @Autowired
    private SalleDao salleDao;

    public Salle addSalle(Salle salle) {
        return salleDao.save(salle);
    }

    public List<Salle> getAllSalles() {
        return (List<Salle>) salleDao.findAll();
    }

    public Salle getSalleById(int salleId) {
        return salleDao.findById(salleId).orElseThrow(() -> new IllegalArgumentException("Salle not found: " + salleId));
    }
}
package com.simplilearn.capstone2.controller;

import com.simplilearn.capstone2.entity.Salle;
import com.simplilearn.capstone2.security.SecurityRoles;
import com.simplilearn.capstone2.service.SalleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class SalleController {

    @Autowired
    private SalleService salleService;

    @PreAuthorize(SecurityRoles.IS_STAFF)
    @PostMapping("/salle/add")
    public Salle addSalle(@RequestBody Salle salle) {
        return salleService.addSalle(salle);
    }

    @GetMapping("/salle/all")
    public List<Salle> getAllSalles() {
        return salleService.getAllSalles();
    }
}
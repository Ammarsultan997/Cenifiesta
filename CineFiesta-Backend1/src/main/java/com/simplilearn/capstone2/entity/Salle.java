package com.simplilearn.capstone2.entity;

import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;

@Entity
public class Salle {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private int salleId;
    private String salleName;
    private int totalSeats;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "branch_id")
    private Branch branch;

    // Constructors
    public Salle() {}

    public Salle(String salleName, int totalSeats) {
        this.salleName = salleName;
        this.totalSeats = totalSeats;
    }

    // Getters and Setters
    public int getSalleId() { return salleId; }
    public void setSalleId(int salleId) { this.salleId = salleId; }
    public String getSalleName() { return salleName; }
    public void setSalleName(String salleName) { this.salleName = salleName; }
    public int getTotalSeats() { return totalSeats; }
    public void setTotalSeats(int totalSeats) { this.totalSeats = totalSeats; }
    public Branch getBranch() { return branch; }
    public void setBranch(Branch branch) { this.branch = branch; }
}
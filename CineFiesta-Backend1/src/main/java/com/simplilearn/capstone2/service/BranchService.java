package com.simplilearn.capstone2.service;

import com.simplilearn.capstone2.dao.BranchDao;
import com.simplilearn.capstone2.entity.Branch;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class BranchService {

    @Autowired
    private BranchDao branchDao;

    public List<Branch> getAllBranches() {
        return (List<Branch>) branchDao.findAll();
    }
}

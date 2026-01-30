package com.example.euribortracker.service;

import com.example.euribortracker.domain.model.Mortgage;
import com.example.euribortracker.domain.model.EuriborTenor;
import com.example.euribortracker.domain.repository.MortgageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class MortgageService {

    private final MortgageRepository repository;

    public MortgageService(MortgageRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<Mortgage> findAll() {
        return repository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public Optional<Mortgage> findById(Long id) {
        return repository.findById(id);
    }

    @Transactional(readOnly = true)
    public List<Mortgage> findByTenor(EuriborTenor tenor) {
        return repository.findByTenorOrderByCreatedAtDesc(tenor);
    }

    @Transactional(readOnly = true)
    public List<Mortgage> search(String name) {
        return repository.findByNameContainingIgnoreCaseOrderByCreatedAtDesc(name);
    }

    @Transactional(readOnly = true)
    public List<Mortgage> findRecentlyUpdated(int limit) {
        return repository.findRecentlyUpdated(limit);
    }

    @Transactional
    public Mortgage save(Mortgage mortgage) {
        return repository.save(mortgage);
    }

    @Transactional
    public void delete(Long id) {
        repository.deleteById(id);
    }

    @Transactional
    public void delete(Mortgage mortgage) {
        repository.delete(mortgage);
    }

    @Transactional(readOnly = true)
    public boolean existsByName(String name) {
        return repository.existsByName(name);
    }

    @Transactional(readOnly = true)
    public long count() {
        return repository.count();
    }
}

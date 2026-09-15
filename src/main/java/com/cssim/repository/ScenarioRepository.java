package com.cssim.repository;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.cssim.model.Scenario;

public interface ScenarioRepository extends MongoRepository<Scenario, String> {

    List<Scenario> findByLabIdOrderByOrderIndexAsc(String labId);

    long countByLabId(String labId);

    void deleteByLabId(String labId);
}

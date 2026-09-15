package com.cssim.repository;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.cssim.model.Lab;

public interface LabRepository extends MongoRepository<Lab, String> {

    List<Lab> findAllByOrderByDisplayOrderAsc();
}

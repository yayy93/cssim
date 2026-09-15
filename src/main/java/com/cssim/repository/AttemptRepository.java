package com.cssim.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.cssim.model.Attempt;
import com.cssim.model.AttemptStatus;

public interface AttemptRepository extends MongoRepository<Attempt, String> {

    List<Attempt> findByUserIdOrderByStartTimeDesc(String userId);

    Optional<Attempt> findFirstByUserIdAndLabIdAndStatus(String userId, String labId, AttemptStatus status);

    List<Attempt> findByUserIdAndStatus(String userId, AttemptStatus status);
}

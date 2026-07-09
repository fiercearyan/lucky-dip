package com.example.brahma.demo.repo;

import com.example.brahma.demo.domain.Draw;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface DrawRepository extends MongoRepository<Draw, Long> {
}

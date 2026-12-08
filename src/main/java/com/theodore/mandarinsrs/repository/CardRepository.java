package com.theodore.mandarinsrs.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.theodore.mandarinsrs.entity.Card;


@Repository
public interface CardRepository extends JpaRepository<Card, Integer> {

    Optional<List<Card>> findByUsername(String username);
}
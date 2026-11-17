package org.example.springbootpractice.repository;

import org.example.springbootpractice.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

}
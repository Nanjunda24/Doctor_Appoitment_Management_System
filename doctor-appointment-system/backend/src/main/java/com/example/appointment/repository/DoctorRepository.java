package com.example.appointment.repository;

import com.example.appointment.entity.Doctor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    Optional<Doctor> findByUserEmail(String email);

    /**
     * Case-insensitive partial match on specialty and doctor name. Pass an empty string to skip a filter.
     */
    @Query("""
            select d from Doctor d
            where lower(d.specialty) like lower(concat('%', :specialty, '%'))
              and lower(d.user.name) like lower(concat('%', :name, '%'))
            """)
    Page<Doctor> search(@Param("specialty") String specialty,
                        @Param("name") String name,
                        Pageable pageable);

    @Query("select distinct d.specialty from Doctor d order by d.specialty")
    List<String> findDistinctSpecialties();
}

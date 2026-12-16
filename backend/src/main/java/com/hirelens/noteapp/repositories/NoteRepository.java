package com.hirelens.noteapp.repositories;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.hirelens.noteapp.models.Note;

@Repository
public interface NoteRepository extends JpaRepository<Note, Long> {
    Page<Note> findByUserId(Long userId, Pageable pageable);
    Page<Note> findByUserIdAndActive(Long userId, boolean active, Pageable pageable);
    Optional<Note> findByIdAndUserId(Long id, Long userId);
}

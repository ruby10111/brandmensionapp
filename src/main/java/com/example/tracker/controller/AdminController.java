package com.example.tracker.controller;

import com.example.tracker.model.Mention;
import com.example.tracker.repository.MentionRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;


import java.util.List;


@RestController
@RequestMapping("/admin")
public class AdminController {
    private final MentionRepository mentionRepository;


    public AdminController(MentionRepository mentionRepository) {
        this.mentionRepository = mentionRepository;
    }


    @GetMapping("/dump")
    public ResponseEntity<List<Mention>> dumpAll() {
        return ResponseEntity.ok(mentionRepository.findAll());
    }


        @DeleteMapping("/mentions")
        public ResponseEntity<Void> deleteAll() {
            mentionRepository.deleteAll();
            return ResponseEntity.noContent().build();
        }
}
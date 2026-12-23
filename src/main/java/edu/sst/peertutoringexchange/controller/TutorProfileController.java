package edu.sst.peertutoringexchange.controller;

import edu.sst.peertutoringexchange.dto.TutorProfileCreateRequest;
import edu.sst.peertutoringexchange.dto.TutorProfilePatchRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileReplaceRequest;
import edu.sst.peertutoringexchange.dto.TutorProfileResponse;
import edu.sst.peertutoringexchange.service.TutorProfileService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/profiles")
public class TutorProfileController {

    private final TutorProfileService tutorProfileService;

    public TutorProfileController(TutorProfileService tutorProfileService) {
        this.tutorProfileService = tutorProfileService;
    }

    @PostMapping
    public ResponseEntity<TutorProfileResponse> create(@Valid @RequestBody TutorProfileCreateRequest request) {
        TutorProfileResponse created = tutorProfileService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    public List<TutorProfileResponse> findAll() {
        return tutorProfileService.findAll();
    }

    @GetMapping("/{id}")
    public TutorProfileResponse findById(@PathVariable Long id) {
        return tutorProfileService.findById(id);
    }

    @PutMapping("/{id}")
    public TutorProfileResponse replace(@PathVariable Long id, @Valid @RequestBody TutorProfileReplaceRequest request) {
        return tutorProfileService.replace(id, request);
    }

    @PatchMapping("/{id}")
    public TutorProfileResponse patch(@PathVariable Long id, @RequestBody TutorProfilePatchRequest request) {
        return tutorProfileService.patch(id, request);
    }

    @GetMapping("/search")
    public List<TutorProfileResponse> searchByTag(@RequestParam String tag) {
        return tutorProfileService.searchByTag(tag);
    }
}

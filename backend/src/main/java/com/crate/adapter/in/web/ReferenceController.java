package com.crate.adapter.in.web;

import com.crate.adapter.in.web.auth.CurrentUsers;
import com.crate.adapter.in.web.dto.ReferenceChangeRequest;
import com.crate.adapter.in.web.dto.ReferencesDto;
import com.crate.application.port.in.ManageReferencesUseCase;
import com.crate.domain.exception.InvalidReferenceException;
import com.crate.domain.model.ReferenceKind;
import com.crate.domain.model.SavedReference;
import com.crate.domain.model.UserId;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Locale;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Biblioteca de referências do usuário logado. Guardar e tirar devolvem a biblioteca inteira,
 * para o frontend não precisar buscar de novo.
 */
@RestController
@RequestMapping("/api/references")
public class ReferenceController {

    private final ManageReferencesUseCase references;

    public ReferenceController(ManageReferencesUseCase references) {
        this.references = references;
    }

    @GetMapping
    public ReferencesDto list(Authentication authentication) {
        return toDto(references.list(owner(authentication)));
    }

    @PostMapping
    public ReferencesDto add(@Valid @RequestBody ReferenceChangeRequest request, Authentication authentication) {
        return toDto(references.add(owner(authentication), kind(request.kind()), request.values()));
    }

    /** Tirar é um POST com corpo (e não DELETE com o texto na URL), porque o nome pode ter qualquer caractere. */
    @PostMapping("/remove")
    public ReferencesDto remove(@Valid @RequestBody ReferenceChangeRequest request, Authentication authentication) {
        var owner = owner(authentication);
        var kind = kind(request.kind());
        List<SavedReference> library = List.of();
        for (var value : request.values()) {
            library = references.remove(owner, kind, value);
        }
        return toDto(library);
    }

    private static ReferencesDto toDto(List<SavedReference> library) {
        return new ReferencesDto(values(library, ReferenceKind.ARTIST), values(library, ReferenceKind.TRACK));
    }

    private static List<String> values(List<SavedReference> library, ReferenceKind kind) {
        return library.stream().filter(r -> r.kind() == kind).map(SavedReference::value).toList();
    }

    private static ReferenceKind kind(String raw) {
        return switch (raw.strip().toLowerCase(Locale.ROOT)) {
            case "artist" -> ReferenceKind.ARTIST;
            case "track" -> ReferenceKind.TRACK;
            default -> throw new InvalidReferenceException("Tipo de referência desconhecido: use artist ou track");
        };
    }

    private static UserId owner(Authentication authentication) {
        return CurrentUsers.require(authentication).id();
    }
}

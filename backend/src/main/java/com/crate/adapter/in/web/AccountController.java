package com.crate.adapter.in.web;

import com.crate.adapter.in.web.auth.CurrentUser;
import com.crate.adapter.in.web.auth.CurrentUsers;
import com.crate.adapter.in.web.auth.LoginOptions;
import com.crate.adapter.in.web.dto.AccountDto;
import com.crate.application.port.in.GetUsageUseCase;
import java.util.List;
import java.util.Locale;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Diz à interface quem está logado, como entrar e quanto da cota de hoje sobrou. */
@RestController
public class AccountController {

    private final GetUsageUseCase usage;
    private final LoginOptions loginOptions;

    public AccountController(GetUsageUseCase usage, LoginOptions loginOptions) {
        this.usage = usage;
        this.loginOptions = loginOptions;
    }

    @GetMapping("/api/me")
    public AccountDto me(Authentication authentication) {
        return CurrentUsers.from(authentication)
                .map(this::signedIn)
                .orElseGet(() -> new AccountDto(false, loginOptions.mode(), loginOptions.providers(), null, List.of()));
    }

    private AccountDto signedIn(CurrentUser user) {
        var allowances = usage.usageOf(user.id()).stream()
                .map(a -> new AccountDto.AllowanceDto(
                        a.kind().name().toLowerCase(Locale.ROOT), a.used(),
                        a.unlimited() ? null : a.limit(), a.unlimited() ? null : a.remaining()))
                .toList();
        var userDto = new AccountDto.UserDto(user.name(), user.avatarUrl().orElse(null), user.provider());
        return new AccountDto(true, loginOptions.mode(), loginOptions.providers(), userDto, allowances);
    }
}

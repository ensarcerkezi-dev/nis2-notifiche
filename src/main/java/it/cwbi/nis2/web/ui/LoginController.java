package it.cwbi.nis2.web.ui;

import it.cwbi.nis2.config.AppSecurityProperties;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class LoginController {

    private final AppSecurityProperties security;

    public LoginController(AppSecurityProperties security) {
        this.security = security;
    }

    @GetMapping("/login")
    public String login(Model model) {
        // le credenziali dimostrative compaiono nella pagina solo se sono effettivamente abilitate
        model.addAttribute("demoUsers", security.demoUsers());
        return "login";
    }
}

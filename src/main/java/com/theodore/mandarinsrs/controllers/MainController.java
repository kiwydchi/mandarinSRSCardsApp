package com.theodore.mandarinsrs.controllers;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import com.theodore.mandarinsrs.service.UserService;
import com.theodore.mandarinsrs.service.UsernameAlreadyExistsException;

import jakarta.servlet.http.HttpSession;

@Controller
public class MainController {

  private final UserService userService;

  public MainController(UserService userService) {
    this.userService = userService;
  }

  public record SettingsRequest(
        int level
    ) {}

  @GetMapping("/")
  public String home(Model model, HttpSession session) {
    String username = (String) session.getAttribute("username");
    model.addAttribute("name", username);
    model.addAttribute("title", "Home page");
    if (username != null) {
      model.addAttribute("currentLevel", userService.findByUsername(username).getHsk());
    }
    return "homepage";
  }


  @GetMapping("/login")
  public String login(Model model) {
    model.addAttribute("title", "Log in page");
    return "login";
  }

  @GetMapping("/register")
  public String register(Model model) {
    model.addAttribute("title", "Register page");
    return "register";
  }

  @PostMapping("/register")
  public String submit(@RequestParam String username,
                     @RequestParam String password,
                     @RequestParam String passwordConfirm,
                     Model model) {
    model.addAttribute("username", username);
    if (!password.equals(passwordConfirm)) {
        model.addAttribute("error", "Passwords do not match");
        model.addAttribute("username", username);
        return "register";
    }

    try {
        userService.register(username, password);
    } catch (UsernameAlreadyExistsException e) {
        model.addAttribute("error", "That username is already taken");
        model.addAttribute("username", username);
        return "register";
    }

    return "redirect:/login?registered";
  }

  @GetMapping("/review")
  public String review(Model model) {
    model.addAttribute("title", "Review page");
    return "review";
  }

  @PostMapping("/settings")
  @ResponseBody
  public void settings(Authentication auth, @RequestBody SettingsRequest req) {
    userService.changeHsk(auth.getName(), req.level());
  }
}
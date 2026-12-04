package com.tr.keycloakdemo.web;

import java.util.Arrays;

import com.tr.keycloakdemo.audit.LoginAuditService;
import com.tr.keycloakdemo.audit.LoginEvent;
import com.tr.keycloakdemo.audit.LoginEventType;
import com.tr.keycloakdemo.config.MeridianProperties;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.util.UriComponentsBuilder;

/** Administrator view of sign-in activity across all users. */
@Controller
@RequiredArgsConstructor
public class AdminController {

  static final String ADMIN_PATH = "/admin";
  private static final int MAX_PAGE = 10_000;
  private static final int MAX_USERNAME_LENGTH = 255;

  private final LoginAuditService auditService;
  private final ActivityRowMapper activityRowMapper;
  private final MeridianProperties properties;

  /**
   * Shows the administration page.
   *
   * @param user only show events for this username; blank for everyone
   * @param type only show events of this type; absent for all types
   * @param page zero-based page number
   * @param model view model
   * @return the admin view
   */
  @GetMapping(ADMIN_PATH)
  public String admin(
      @RequestParam(required = false) @Size(max = MAX_USERNAME_LENGTH) String user,
      @RequestParam(required = false) LoginEventType type,
      @RequestParam(defaultValue = "0") @Min(0) @Max(MAX_PAGE) int page,
      Model model) {
    final String username = user == null || user.isBlank() ? null : user;
    final Page<LoginEvent> results = auditService.searchActivity(username, type, page);

    model.addAttribute("summary", auditService.summarise());
    model.addAttribute("rows", activityRowMapper.toRows(results.getContent()));
    model.addAttribute("results", results);
    model.addAttribute("usernames", auditService.listUsernames());
    model.addAttribute("eventTypes", Arrays.asList(LoginEventType.values()));
    model.addAttribute("selectedUser", username);
    model.addAttribute("selectedType", type);
    model.addAttribute("previousPageUrl",
        results.hasPrevious() ? pageUrl(username, type, page - 1) : null);
    model.addAttribute("nextPageUrl", results.hasNext() ? pageUrl(username, type, page + 1) : null);
    model.addAttribute("keycloakAdminUrl", properties.keycloak().adminConsoleUrl());
    return "admin";
  }

  private static String pageUrl(String username, LoginEventType type, int page) {
    final UriComponentsBuilder builder = UriComponentsBuilder.fromPath(ADMIN_PATH);
    if (username != null) {
      builder.queryParam("user", username);
    }
    if (type != null) {
      builder.queryParam("type", type.name());
    }
    return builder.queryParam("page", page).encode().build().toUriString();
  }
}

package com.tr.keycloakdemo.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import com.tr.keycloakdemo.TestUsers;
import org.junit.jupiter.api.Test;

class UserProfileViewTest {

  @Test
  void buildsProfileWithNameInitialsAndApplicationRolesOnly() {
    final UserProfileView profile = UserProfileView.from(TestUsers.daniel());

    assertThat(profile.displayName()).isEqualTo("Daniel Hughes");
    assertThat(profile.initials()).isEqualTo("DH");
    assertThat(profile.username()).isEqualTo("daniel.hughes");
    assertThat(profile.email()).isEqualTo("daniel.hughes@meridian.example");
    assertThat(profile.emailVerified()).isTrue();
    assertThat(profile.roles()).containsExactly("user");
  }

  @Test
  void sortsRolesAndReportsAdministrators() {
    final UserProfileView profile = UserProfileView.from(TestUsers.olivia());

    assertThat(profile.roles()).containsExactly("admin", "user");
    assertThat(profile.hasRole("admin")).isTrue();
  }

  @Test
  void fallsBackToUsernameWhenNoNameIsAvailable() {
    final UserProfileView profile = UserProfileView.from(
        TestUsers.user("subject-1", "j.smith", "", "", List.of()));

    assertThat(profile.displayName()).isEqualTo("j.smith");
    assertThat(profile.initials()).isEqualTo("JS");
    assertThat(profile.roles()).isEmpty();
  }
}

package ru.fa.boardgames.web;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Интеграционные тесты веб-слоя и разграничения прав.
 *
 * Поднимается полный контекст Spring Boot с профилем h2 и демонстрационными
 * данными. Проверяются публичные страницы, вход, роли ADMIN/PLAYER
 * и обработка ошибок 404.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class WebSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("Каталог игр доступен без входа")
    void catalogIsAvailableToGuests() throws Exception {
        mockMvc.perform(get("/games"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Каталог настольных игр")));
    }

    @Test
    @DisplayName("Страница сессий требует входа")
    void sessionsPageRequiresLogin() throws Exception {
        mockMvc.perform(get("/sessions"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test
    @DisplayName("Вход с демонстрационными данными администратора")
    void adminCanLoginWithDemoCredentials() throws Exception {
        mockMvc.perform(formLogin().user("admin").password("admin123"))
                .andExpect(authenticated().withUsername("admin"));
    }

    @Test
    @DisplayName("Неверный пароль не пропускает в систему")
    void loginWithWrongPasswordFails() throws Exception {
        mockMvc.perform(formLogin().user("admin").password("wrong"))
                .andExpect(unauthenticated());
    }

    @Test
    @WithUserDetails(value = "player1",
            userDetailsServiceBeanName = "customUserDetailsService")
    @DisplayName("Игрок не может открыть создание сессии - 403")
    void playerCannotOpenSessionCreation() throws Exception {
        mockMvc.perform(get("/sessions/new"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithUserDetails(value = "admin",
            userDetailsServiceBeanName = "customUserDetailsService")
    @DisplayName("Администратор открывает форму создания сессии")
    void adminCanOpenSessionCreation() throws Exception {
        mockMvc.perform(get("/sessions/new"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Новая игровая сессия")));
    }

    @Test
    @WithUserDetails(value = "admin",
            userDetailsServiceBeanName = "customUserDetailsService")
    @DisplayName("Несуществующая игра даёт страницу 404")
    void missingGameReturns404() throws Exception {
        mockMvc.perform(get("/games/999999/edit"))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("не найдена")));
    }

    @Test
    @WithUserDetails(value = "admin",
            userDetailsServiceBeanName = "customUserDetailsService")
    @DisplayName("Несуществующий адрес даёт страницу 404, а не 500")
    void unknownAddressReturns404() throws Exception {
        mockMvc.perform(get("/no-such-page"))
                .andExpect(status().isNotFound())
                .andExpect(content().string(containsString("Страница не найдена")));
    }
}

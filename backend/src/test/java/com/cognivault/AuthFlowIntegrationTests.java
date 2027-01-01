package com.cognivault;

import com.cognivault.tenant.entity.Tenant;
import com.cognivault.tenant.repository.TenantRepository;
import com.cognivault.user.entity.Role;
import com.cognivault.user.entity.User;
import com.cognivault.user.repository.RoleRepository;
import com.cognivault.user.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthFlowIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void createRoles() {
        roleRepository.saveAll(java.util.List.of(
            role("TENANT_ADMIN"),
            role("USER"),
            role("SUPER_ADMIN")
        ));
    }

    @Test
    void authAndTenantFlowsWork() throws Exception {
        Tenant firstTenant = createTenant("first");
        JsonNode registered = register(firstTenant.getId(), "admin@first.com");
        assertThat(registered.get("roles").get(0).asText())
            .isEqualTo("TENANT_ADMIN");

        User savedUser = userRepository.findByEmail("admin@first.com")
            .orElseThrow();
        assertThat(savedUser.getPassword()).isNotEqualTo("password123");
        assertThat(passwordEncoder.matches("password123", savedUser.getPassword()))
            .isTrue();

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email":"admin@first.com","password":"wrong-password"}
                    """))
            .andExpect(status().isUnauthorized());

        JsonNode tokens = login("admin@first.com", "password123");
        String accessToken = tokens.get("accessToken").asText();
        String refreshToken = tokens.get("refreshToken").asText();

        mockMvc.perform(get("/api/v1/users/me")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(result -> assertThat(
                objectMapper.readTree(result.getResponse().getContentAsString())
                    .get("email").asText()
            ).isEqualTo("admin@first.com"));

        JsonNode refreshed = readJson(mockMvc.perform(post("/api/v1/auth/refresh")
                .header("Authorization", "Bearer " + refreshToken))
            .andExpect(status().isOk())
            .andReturn());
        assertThat(refreshed.get("accessToken").asText()).isNotBlank();
        assertThat(refreshed.get("refreshToken").asText()).isNotBlank();

        mockMvc.perform(get("/api/v1/users/tenant/" + firstTenant.getId())
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk());

        Tenant secondTenant = createTenant("second");
        register(secondTenant.getId(), "admin@second.com");
        JsonNode secondTokens = login("admin@second.com", "password123");

        mockMvc.perform(get("/api/v1/users/tenant/" + secondTenant.getId())
                .header(
                    "Authorization",
                    "Bearer " + secondTokens.get("accessToken").asText()
                ))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/users/tenant/" + secondTenant.getId())
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/users/me")
                .header("Authorization", "Bearer not-a-valid-token"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void documentUploadRequiresAndAcceptsAccessToken() throws Exception {
        Tenant tenant = createTenant("document-upload");
        register(tenant.getId(), "upload@first.com");
        JsonNode tokens = login("upload@first.com", "password123");
        String accessToken = tokens.get("accessToken").asText();
        MockMultipartFile emptyFile = new MockMultipartFile(
            "file",
            "empty.txt",
            MediaType.TEXT_PLAIN_VALUE,
            new byte[0]
        );

        mockMvc.perform(multipart("/api/v1/documents/upload")
                .file(emptyFile))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(multipart("/api/v1/documents/upload")
                .file(emptyFile)
                .header("Authorization", "Bearer " + tokens.get("refreshToken").asText()))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(multipart("/api/v1/documents/upload")
                .file(emptyFile)
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isBadRequest());
    }

    @Test
    void documentUploadPreflightAllowsBrowserAuthorizationHeader() throws Exception {
        mockMvc.perform(options("/api/v1/documents/upload")
                .header("Origin", "http://localhost:3000")
                .header("Access-Control-Request-Method", "POST")
                .header(
                    "Access-Control-Request-Headers",
                    "authorization,content-type"
                ))
            .andExpect(status().isOk())
            .andExpect(result -> {
                assertThat(result.getResponse()
                        .getHeader("Access-Control-Allow-Origin"))
                    .isEqualTo("http://localhost:3000");
                assertThat(result.getResponse()
                        .getHeader("Access-Control-Allow-Headers"))
                    .containsIgnoringCase("authorization");
            });
    }

    private Role role(String name) {
        Role role = new Role();
        role.setName(name);
        return role;
    }

    private Tenant createTenant(String slug) {
        Tenant tenant = new Tenant();
        tenant.setName(slug);
        tenant.setSlug(slug);
        return tenantRepository.saveAndFlush(tenant);
    }

    private JsonNode register(Long tenantId, String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    java.util.Map.of(
                        "tenantId", tenantId,
                        "name", "Admin User",
                        "email", email,
                        "password", "password123"
                    )
                )))
            .andExpect(status().isCreated())
            .andReturn();
        return readJson(result);
    }

    private JsonNode login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    java.util.Map.of("email", email, "password", password)
                )))
            .andExpect(status().isOk())
            .andReturn();
        return readJson(result);
    }

    private JsonNode readJson(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }
}

package com.tfg.pixelpet;

import static org.assertj.core.api.Assertions.assertThat;

import com.tfg.pixelpet.model.Logro;
import com.tfg.pixelpet.model.ObjetoInventario;
import com.tfg.pixelpet.model.Objeto;
import com.tfg.pixelpet.model.Mascota;
import com.tfg.pixelpet.model.Usuario;
import com.tfg.pixelpet.model.LogroUsuario;
import com.tfg.pixelpet.repository.LogroRepository;
import com.tfg.pixelpet.repository.ObjetoInventarioRepository;
import com.tfg.pixelpet.repository.ObjetoRepository;
import com.tfg.pixelpet.repository.MascotaRepository;
import com.tfg.pixelpet.repository.LogroUsuarioRepository;
import com.tfg.pixelpet.repository.UsuarioRepository;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.support.EncodedResource;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.test.context.ContextConfiguration;

@SpringBootTest(properties = {
    "debug=false",
    "logging.level.org.springframework=INFO",
    "logging.level.org.hibernate.SQL=INFO"
})
@EnabledIfEnvironmentVariable(named = "RUN_DB_TESTS", matches = "true")
@ContextConfiguration(initializers = PruebaIntegracionBaseDatos.SchemaInitializer.class)
class PruebaIntegracionBaseDatos {

    @Autowired
    private UsuarioRepository userRepository;

    @Autowired
    private MascotaRepository petRepository;

    @Autowired
    private ObjetoRepository itemRepository;

    @Autowired
    private ObjetoInventarioRepository inventoryItemRepository;

    @Autowired
    private LogroRepository achievementRepository;

    @Autowired
    private LogroUsuarioRepository userAchievementRepository;

    @Test
    void repositoriesCreateAndReadDataFromSupabase() {
        UUID userId = null;
        UUID petId = null;
        UUID inventoryItemId = null;
        UUID userAchievementId = null;

        try {
            String uniqueSuffix = UUID.randomUUID().toString();

            Usuario user = new Usuario();
            user.setEmail("phase2-" + uniqueSuffix + "@pixelpet.test");
            user.setUsername("phase2_" + uniqueSuffix.substring(0, 8));
            user.setFriendCode("PX-" + uniqueSuffix.substring(0, 6).toUpperCase());
            user.setPasswordHash("$2a$10$phase2placeholderhash");
            Usuario savedUser = userRepository.saveAndFlush(user);
            userId = savedUser.getId();

            Mascota pet = new Mascota();
            pet.setUser(savedUser);
            pet.setName("Pixel");
            Mascota savedPet = petRepository.saveAndFlush(pet);
            petId = savedPet.getId();

            Objeto apple = itemRepository.findByCode("APPLE").orElseThrow();
            ObjetoInventario inventoryItem = new ObjetoInventario();
            inventoryItem.setUser(savedUser);
            inventoryItem.setItem(apple);
            inventoryItem.setQuantity(2);
            ObjetoInventario savedInventoryItem = inventoryItemRepository.saveAndFlush(inventoryItem);
            inventoryItemId = savedInventoryItem.getId();

            Logro firstMeal = achievementRepository.findByCode("FIRST_MEAL").orElseThrow();
            LogroUsuario userAchievement = new LogroUsuario();
            userAchievement.setUser(savedUser);
            userAchievement.setAchievement(firstMeal);
            userAchievement.setUnlockedAt(Instant.now());
            LogroUsuario savedUserAchievement = userAchievementRepository.saveAndFlush(userAchievement);
            userAchievementId = savedUserAchievement.getId();

            assertThat(userRepository.existsByEmail(savedUser.getEmail())).isTrue();
            assertThat(petRepository.findByUserId(userId).orElseThrow().getId()).isEqualTo(savedPet.getId());
            assertThat(itemRepository.findByCode("APPLE").orElseThrow().getId()).isEqualTo(apple.getId());
            assertThat(inventoryItemRepository.findByUserId(userId)).hasSize(1);
            assertThat(userAchievementRepository.existsByUserIdAndAchievementId(userId, firstMeal.getId())).isTrue();
        } finally {
            deleteIfPresent(userAchievementRepository, userAchievementId);
            deleteIfPresent(inventoryItemRepository, inventoryItemId);
            deleteIfPresent(petRepository, petId);
            deleteIfPresent(userRepository, userId);
        }
    }

    private static <T> void deleteIfPresent(org.springframework.data.jpa.repository.JpaRepository<T, UUID> repository, UUID id) {
        if (id != null && repository.existsById(id)) {
            repository.deleteById(id);
            repository.flush();
        }
    }

    static class SchemaInitializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {

        @Override
        public void initialize(ConfigurableApplicationContext applicationContext) {
            String dbUrl = requiredEnv("DB_URL");
            String dbUsername = requiredEnv("DB_USERNAME");
            String dbPassword = requiredEnv("DB_PASSWORD");

            DriverManagerDataSource dataSource = new DriverManagerDataSource(dbUrl, dbUsername, dbPassword);

            Path databaseDocsPath = resolveDatabaseDocsPath();

            try (Connection connection = dataSource.getConnection()) {
                executeSql(connection, databaseDocsPath.resolve("schema.sql"));
                executeSql(connection, databaseDocsPath.resolve("seed-data.sql"));
            } catch (Exception exception) {
                throw new IllegalStateException("Could not prepare Supabase schema for integration tests.", exception);
            }
        }

        private static void executeSql(Connection connection, Path path) {
            FileSystemResource resource = new FileSystemResource(path);
            ScriptUtils.executeSqlScript(connection, new EncodedResource(resource, StandardCharsets.UTF_8));
        }

        private static Path resolveDatabaseDocsPath() {
            Path fromRepositoryRoot = Path.of("docs", "database");
            if (Files.isDirectory(fromRepositoryRoot)) {
                return fromRepositoryRoot;
            }

            Path fromBackendDirectory = Path.of("..", "docs", "database");
            if (Files.isDirectory(fromBackendDirectory)) {
                return fromBackendDirectory;
            }

            throw new IllegalStateException("Could not locate docs/database directory.");
        }

        private static String requiredEnv(String name) {
            String value = System.getenv(name);
            if (value == null || value.isBlank()) {
                throw new IllegalStateException("Missing required environment variable: " + name);
            }
            return value;
        }
    }
}

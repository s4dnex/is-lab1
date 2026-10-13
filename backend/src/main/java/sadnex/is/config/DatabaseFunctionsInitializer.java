package sadnex.is.config;

import jakarta.annotation.PostConstruct;
import jakarta.persistence.EntityManagerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

@Component
public class DatabaseFunctionsInitializer {

    private final DataSource dataSource;
    private final Resource script;

    public DatabaseFunctionsInitializer(DataSource dataSource,
                                        EntityManagerFactory entityManagerFactory,
                                        @Value("classpath:db/functions.sql") Resource script) {
        this.dataSource = dataSource;
        this.script = script;
    }

    @PostConstruct
    public void createFunctions() throws SQLException, IOException {
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute(script.getContentAsString(StandardCharsets.UTF_8));
        }
    }
}

package sadnex.is.config;

import jakarta.persistence.EntityManagerFactory;
import org.eclipse.persistence.config.PersistenceUnitProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.orm.jpa.LocalContainerEntityManagerFactoryBean;
import org.springframework.orm.jpa.vendor.EclipseLinkJpaVendorAdapter;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.EnableTransactionManagement;

import javax.sql.DataSource;
import java.util.Map;

@Configuration
@EnableJpaRepositories("sadnex.is.repository")
@EnableTransactionManagement
public class PersistenceConfig {

    @Bean
    public LocalContainerEntityManagerFactoryBean entityManagerFactory(DataSource dataSource) {
        LocalContainerEntityManagerFactoryBean factory = new LocalContainerEntityManagerFactoryBean();
        factory.setDataSource(dataSource);
        factory.setPackagesToScan("sadnex.is.entity");
        factory.setJpaVendorAdapter(new EclipseLinkJpaVendorAdapter());
        factory.setJpaPropertyMap(Map.of(
                // Entity classes are used as they are: there is no load-time weaver to instrument them.
                PersistenceUnitProperties.WEAVING, "false",
                // Database functions change rows behind the back of the ORM,
                // so entities must not outlive the transaction that loaded them.
                PersistenceUnitProperties.CACHE_SHARED_DEFAULT, "false",
                // The tables are created from the entity classes, unless they already exist.
                PersistenceUnitProperties.DDL_GENERATION, PersistenceUnitProperties.CREATE_ONLY,
                // Connect and create the tables when the factory is built rather than on first use.
                PersistenceUnitProperties.DEPLOY_ON_STARTUP, "true",
                // EclipseLink logs every database error as a warning, including the ones the special
                // operations raise on purpose. Errors that are not expected are logged by the error handler.
                PersistenceUnitProperties.LOGGING_LOGGER, "JavaLogger",
                PersistenceUnitProperties.LOGGING_LEVEL, "SEVERE"
        ));
        return factory;
    }

    @Bean
    public PlatformTransactionManager transactionManager(EntityManagerFactory entityManagerFactory) {
        return new JpaTransactionManager(entityManagerFactory);
    }
}

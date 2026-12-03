package market.cosmocats.storage;

import org.springframework.data.jpa.repository.JpaRepository;

public interface Categories extends JpaRepository<CategoryRow, String> {}

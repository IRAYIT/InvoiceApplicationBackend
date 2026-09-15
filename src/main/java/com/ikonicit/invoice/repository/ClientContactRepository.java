package com.ikonicit.invoice.repository;
import com.ikonicit.invoice.entity.ClientContact;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ClientContactRepository extends JpaRepository<ClientContact, Long> {
    List<ClientContact> findByClientId(Long clientId);
}
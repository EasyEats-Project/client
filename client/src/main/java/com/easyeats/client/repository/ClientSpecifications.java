package com.easyeats.client.repository;

import com.easyeats.client.model.Client;
import com.easyeats.client.model.ClientStatus;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ClientSpecifications {

    private ClientSpecifications() {
    }

    /** Filtros opcionais: status exato e busca por trecho da razão social ou do nome fantasia. */
    public static Specification<Client> filter(ClientStatus status, String nome) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (nome != null && !nome.isBlank()) {
                String like = "%" + nome.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("razaoSocial")), like),
                        cb.like(cb.lower(root.get("nomeFantasia")), like)));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}

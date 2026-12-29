package br.com.bytestore.catalog.category.dto;

import br.com.bytestore.catalog.category.Category;
import java.util.UUID;

public record CategoryResponse(
        UUID id,
        String name,
        String description
) {

    public static CategoryResponse from(Category category) {
        return new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getDescription()
        );
    }
}

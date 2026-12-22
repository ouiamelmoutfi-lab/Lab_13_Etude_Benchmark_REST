package ma.ensmarrakech.benchmark.catalogue;

import java.math.BigDecimal;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class Catalogue {
    private final CategoryRepository categories;
    private final ItemRepository items;

    public Catalogue(CategoryRepository categories, ItemRepository items) {
        this.categories = categories;
        this.items = items;
    }

    public Slice<CategoryView> categories(int page, int size) {
        return Slice.from(categories.findAll(page(page, size)).map(CategoryView::from));
    }

    public CategoryView category(long id) {
        return CategoryView.from(categoryEntity(id));
    }

    @Transactional
    public CategoryView saveCategory(Long id, CategoryForm input) {
        Category entity = id == null ? new Category() : categoryEntity(id);
        entity.setCode(required(input.code));
        entity.setName(required(input.name));
        return CategoryView.from(categories.save(entity));
    }

    @Transactional
    public void deleteCategory(long id) {
        categories.delete(categoryEntity(id));
    }

    public Slice<ItemView> items(Long categoryId, int page, int size) {
        PageRequest paging = page(page, size);
        Page<Item> result = categoryId == null ? items.findAll(paging) : items.findByCategoryId(categoryId, paging);
        return Slice.from(result.map(ItemView::from));
    }

    public Slice<ItemView> categoryItems(long categoryId, int page, int size) {
        categoryEntity(categoryId);
        return items(categoryId, page, size);
    }

    public ItemView item(long id) {
        return ItemView.from(itemEntity(id));
    }

    @Transactional
    public ItemView saveItem(Long id, ItemForm input) {
        Item entity = id == null ? new Item() : itemEntity(id);
        if (input.price == null || input.stock == null) {
            throw new IllegalArgumentException("price et stock sont obligatoires");
        }
        entity.setSku(required(input.sku));
        entity.setName(required(input.name));
        entity.setPrice(input.price);
        entity.setStock(input.stock);
        entity.setDescription(input.description);
        long relation = input.categoryId != null ? input.categoryId : parseCategory(input.category);
        entity.setCategory(categoryEntity(relation));
        return ItemView.from(items.save(entity));
    }

    @Transactional
    public void deleteItem(long id) {
        items.delete(itemEntity(id));
    }

    private Category categoryEntity(long id) {
        return categories.findById(id).orElseThrow(() -> new NoSuchElementException("Catégorie " + id));
    }

    private Item itemEntity(long id) {
        return items.findById(id).orElseThrow(() -> new NoSuchElementException("Article " + id));
    }

    private static PageRequest page(int page, int size) {
        return PageRequest.of(page, Math.min(size, 1000), Sort.by("id"));
    }

    private static String required(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Champ obligatoire");
        }
        return value;
    }

    private static long parseCategory(String link) {
        if (link == null || !link.matches(".*/categories/[0-9]+")) {
            throw new IllegalArgumentException("Une catégorie est obligatoire");
        }
        return Long.parseLong(link.substring(link.lastIndexOf('/') + 1));
    }

    public record CategoryForm(String code, String name) {}
    public record ItemForm(String sku, String name, BigDecimal price, Integer stock,
                           String description, String category, Long categoryId) {}
    public record CategoryView(long id, String code, String name, String updatedAt) {
        static CategoryView from(Category c) {
            return new CategoryView(c.getId(), c.getCode(), c.getName(), c.getUpdatedAt().toString());
        }
    }
    public record ItemView(long id, String sku, String name, BigDecimal price, int stock,
                           Long categoryId, String description, String updatedAt) {
        static ItemView from(Item i) {
            return new ItemView(i.getId(), i.getSku(), i.getName(), i.getPrice(), i.getStock(),
                    i.getCategory().getId(), i.getDescription(), i.getUpdatedAt().toString());
        }
    }
    public record Slice<T>(List<T> content, int number, int size, long totalElements, int totalPages) {
        static <T> Slice<T> from(Page<T> page) {
            return new Slice<>(page.getContent(), page.getNumber(), page.getSize(),
                    page.getTotalElements(), page.getTotalPages());
        }
    }
}

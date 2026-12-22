package ma.ensmarrakech.benchmark;

import java.net.URI;
import java.util.NoSuchElementException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import ma.ensmarrakech.benchmark.catalogue.Catalogue;
import ma.ensmarrakech.benchmark.catalogue.Catalogue.*;

@RestController
class CatalogueController {
    private final Catalogue catalogue;

    CatalogueController(Catalogue catalogue) { this.catalogue = catalogue; }

    @GetMapping("/categories")
    Slice<CategoryView> categories(@RequestParam(defaultValue="0") int page,
                                   @RequestParam(defaultValue="50") int size) {
        return catalogue.categories(page, size);
    }
    @GetMapping("/categories/{id}")
    CategoryView category(@PathVariable long id) { return catalogue.category(id); }
    @PostMapping("/categories")
    ResponseEntity<CategoryView> postCategory(@RequestBody CategoryForm input) {
        CategoryView result = catalogue.saveCategory(null, input);
        return ResponseEntity.created(URI.create("/categories/" + result.id())).body(result);
    }
    @PutMapping("/categories/{id}")
    CategoryView putCategory(@PathVariable long id, @RequestBody CategoryForm input) {
        return catalogue.saveCategory(id, input);
    }
    @DeleteMapping("/categories/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteCategory(@PathVariable long id) { catalogue.deleteCategory(id); }

    @GetMapping("/categories/{id}/items")
    Slice<ItemView> categoryItems(@PathVariable long id, @RequestParam(defaultValue="0") int page,
                                   @RequestParam(defaultValue="50") int size) {
        return catalogue.categoryItems(id, page, size);
    }
    @GetMapping("/items")
    Slice<ItemView> items(@RequestParam(required=false) Long categoryId,
                           @RequestParam(defaultValue="0") int page,
                           @RequestParam(defaultValue="50") int size) {
        return catalogue.items(categoryId, page, size);
    }
    @GetMapping("/items/{id}")
    ItemView item(@PathVariable long id) { return catalogue.item(id); }
    @PostMapping("/items")
    ResponseEntity<ItemView> postItem(@RequestBody ItemForm input) {
        ItemView result = catalogue.saveItem(null, input);
        return ResponseEntity.created(URI.create("/items/" + result.id())).body(result);
    }
    @PutMapping("/items/{id}")
    ItemView putItem(@PathVariable long id, @RequestBody ItemForm input) { return catalogue.saveItem(id, input); }
    @DeleteMapping("/items/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteItem(@PathVariable long id) { catalogue.deleteItem(id); }

    @ExceptionHandler(NoSuchElementException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    void missing() {}

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    void conflict() {}

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    void invalid() {}
}

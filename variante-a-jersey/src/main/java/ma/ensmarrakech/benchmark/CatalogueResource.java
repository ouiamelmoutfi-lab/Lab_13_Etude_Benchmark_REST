package ma.ensmarrakech.benchmark;

import java.net.URI;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.springframework.stereotype.Component;
import ma.ensmarrakech.benchmark.catalogue.Catalogue;
import ma.ensmarrakech.benchmark.catalogue.Catalogue.*;

@Component
@Path("/")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class CatalogueResource {
    private final Catalogue catalogue;

    public CatalogueResource(Catalogue catalogue) { this.catalogue = catalogue; }

    @GET @Path("categories")
    public Slice<CategoryView> categories(@QueryParam("page") @DefaultValue("0") int page,
                                          @QueryParam("size") @DefaultValue("50") int size) {
        return catalogue.categories(page, size);
    }
    @GET @Path("categories/{id}")
    public CategoryView category(@PathParam("id") long id) { return catalogue.category(id); }
    @POST @Path("categories")
    public Response postCategory(CategoryForm form) {
        CategoryView created = catalogue.saveCategory(null, form);
        return Response.created(URI.create("/categories/" + created.id())).entity(created).build();
    }
    @PUT @Path("categories/{id}")
    public CategoryView putCategory(@PathParam("id") long id, CategoryForm form) {
        return catalogue.saveCategory(id, form);
    }
    @DELETE @Path("categories/{id}")
    public Response deleteCategory(@PathParam("id") long id) {
        catalogue.deleteCategory(id);
        return Response.noContent().build();
    }
    @GET @Path("categories/{id}/items")
    public Slice<ItemView> categoryItems(@PathParam("id") long id,
                                         @QueryParam("page") @DefaultValue("0") int page,
                                         @QueryParam("size") @DefaultValue("50") int size) {
        return catalogue.categoryItems(id, page, size);
    }
    @GET @Path("items")
    public Slice<ItemView> items(@QueryParam("categoryId") Long categoryId,
                                 @QueryParam("page") @DefaultValue("0") int page,
                                 @QueryParam("size") @DefaultValue("50") int size) {
        return catalogue.items(categoryId, page, size);
    }
    @GET @Path("items/{id}")
    public ItemView item(@PathParam("id") long id) { return catalogue.item(id); }
    @POST @Path("items")
    public Response postItem(ItemForm form) {
        ItemView created = catalogue.saveItem(null, form);
        return Response.created(URI.create("/items/" + created.id())).entity(created).build();
    }
    @PUT @Path("items/{id}")
    public ItemView putItem(@PathParam("id") long id, ItemForm form) {
        return catalogue.saveItem(id, form);
    }
    @DELETE @Path("items/{id}")
    public Response deleteItem(@PathParam("id") long id) {
        catalogue.deleteItem(id);
        return Response.noContent().build();
    }
}

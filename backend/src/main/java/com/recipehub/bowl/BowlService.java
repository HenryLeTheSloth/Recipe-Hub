package com.recipehub.bowl;

import com.recipehub.bowl.ai.BowlPromptLine;
import com.recipehub.bowl.dto.BowlItemRequest;
import com.recipehub.bowl.dto.BowlRequest;
import com.recipehub.bowl.dto.BowlSummary;
import com.recipehub.bowl.dto.BowlView;
import com.recipehub.catalog.Ingredient;
import com.recipehub.catalog.IngredientRepository;
import com.recipehub.catalog.IngredientStatus;
import com.recipehub.common.ApiException;
import com.recipehub.common.ErrorCode;
import com.recipehub.recipe.Difficulty;
import com.recipehub.recipe.RecipeService;
import com.recipehub.recipe.dto.RecipeIngredientRequest;
import com.recipehub.recipe.dto.RecipeRequest;
import com.recipehub.user.AppUserDetails;
import com.recipehub.user.UserRepository;
import java.text.Normalizer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class BowlService {

    private final BowlRepository bowls;
    private final AiReviewRepository reviews;
    private final IngredientRepository ingredients;
    private final UserRepository users;
    private final RecipeService recipes;

    public record RecipeRef(Long id, String slug) {
    }

    public BowlService(BowlRepository bowls, AiReviewRepository reviews, IngredientRepository ingredients,
                       UserRepository users, RecipeService recipes) {
        this.bowls = bowls;
        this.reviews = reviews;
        this.ingredients = ingredients;
        this.users = users;
        this.recipes = recipes;
    }

    @Transactional(readOnly = true)
    public List<BowlSummary> listMine(AppUserDetails actor) {
        List<Bowl> mine = bowls.findByUser_IdOrderByUpdatedAtDescIdDesc(actor.id());
        if (mine.isEmpty()) return List.of();
        Map<Long, Integer> scores = new HashMap<>();
        reviews.lastScores(mine.stream().map(Bowl::getId).toList())
                .forEach(row -> scores.put((Long) row[0], (Integer) row[1]));
        return mine.stream().map(b -> new BowlSummary(b.getId(), b.getName(), b.getItems().size(),
                scores.get(b.getId()), b.getUpdatedAt())).toList();
    }

    public BowlView create(AppUserDetails actor, String name) {
        return view(bowls.save(new Bowl(users.getReferenceById(actor.id()), clean(name))));
    }

    @Transactional(readOnly = true)
    public BowlView get(AppUserDetails actor, Long id) {
        return view(requireOwned(actor.id(), id));
    }

    /** Thay toàn bộ tên + dòng; kiểm tra hết trước khi đụng vào entity. */
    public BowlView update(AppUserDetails actor, Long id, BowlRequest r) {
        Bowl bowl = requireOwned(actor.id(), id);
        List<Long> ids = r.items().stream().map(BowlItemRequest::ingredientId).toList();
        if (Set.copyOf(ids).size() != ids.size()) {
            throw new ApiException(ErrorCode.DUPLICATE_INGREDIENT, "Mỗi nguyên liệu chỉ được xuất hiện một lần");
        }
        Map<Long, Ingredient> byId = ingredients.findAllById(ids).stream()
                .filter(i -> i.getStatus() == IngredientStatus.APPROVED)
                .collect(Collectors.toMap(Ingredient::getId, Function.identity()));
        if (byId.size() != ids.size()) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "Nguyên liệu không tồn tại hoặc chưa được duyệt");
        }
        bowl.reset(clean(r.name()));
        r.items().forEach(i -> bowl.addItem(byId.get(i.ingredientId()), i.quantity(), i.unit()));
        return view(bowls.saveAndFlush(bowl));
    }

    public void delete(AppUserDetails actor, Long id) {
        bowls.delete(requireOwned(actor.id(), id));
    }

    /** Bát của người khác coi như không tồn tại. */
    @Transactional(readOnly = true)
    public Bowl requireOwned(Long userId, Long bowlId) {
        return bowls.findByIdAndUser_Id(bowlId, userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "Không tìm thấy bát"));
    }

    /** Dòng gửi cho AI; nạp trong transaction vì review() chạy ngoài transaction. */
    @Transactional(readOnly = true)
    public List<BowlPromptLine> promptLines(Long userId, Long bowlId) {
        return requireOwned(userId, bowlId).getItems().stream()
                .map(i -> new BowlPromptLine(i.getIngredient().getName(), i.getQuantity(), i.getUnit())).toList();
    }

    /** Bản nháp công thức từ các dòng bát; người dùng tự viết bước rồi gửi duyệt. */
    public RecipeRef toRecipe(AppUserDetails actor, Long bowlId) {
        Bowl bowl = requireOwned(actor.id(), bowlId);
        if (bowl.getItems().isEmpty()) throw new ApiException(ErrorCode.BOWL_EMPTY, "Bát đang trống");
        String title = bowl.getName().length() < 3 ? "Món từ " + bowl.getName() : bowl.getName();
        var lines = bowl.getItems().stream()
                .map(i -> new RecipeIngredientRequest(i.getIngredient().getId(), i.getQuantity(), i.getUnit(), null))
                .toList();
        var r = recipes.create(actor, new RecipeRequest(title, null, null, 2, 0, 0, Difficulty.EASY, null,
                Set.of(), lines, List.of()));
        return new RecipeRef(r.id(), r.slug());
    }

    private static String clean(String name) {
        return Normalizer.normalize(name.strip(), Normalizer.Form.NFC);
    }

    static BowlView view(Bowl b) {
        return new BowlView(b.getId(), b.getName(), b.getItems().stream().map(i -> new BowlView.BowlLine(
                i.getIngredient().getId(), i.getIngredient().getName(), i.getIngredient().getEmoji(),
                i.getIngredient().getIngredientGroup(), i.getQuantity(), i.getUnit())).toList(), b.getUpdatedAt());
    }
}

package mezz.jei.test.gui.bookmarks;

import com.mojang.blaze3d.platform.InputConstants;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.runtime.IJeiKeyMapping;
import mezz.jei.common.input.IInternalKeyMappings;
import mezz.jei.gui.bookmarks.hotkeys.BookmarkGhostOverlay;
import mezz.jei.gui.bookmarks.hotkeys.BookmarkHotkeyAction;
import mezz.jei.gui.bookmarks.hotkeys.BookmarkRecipeOverlayPlan;
import mezz.jei.gui.input.InputType;
import mezz.jei.gui.input.UserInput;
import mezz.jei.gui.recipes.RecipeGhostOverlayInputHandler;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class BookmarkGhostOverlayTest {
	@Test
	public void createRejectsNonCraftingRecipes() {
		BookmarkRecipeOverlayPlan plan = BookmarkRecipeOverlayPlan
			.fromHotkeyAction(BookmarkHotkeyAction.OVERLAY_RECIPE, OptionalInt.empty())
			.orElseThrow();
		IRecipeLayoutDrawable<?> recipeLayout = createRecipeLayout(RecipeTypes.SMELTING, List.of());

		Optional<BookmarkGhostOverlay> overlay = BookmarkGhostOverlay.create(plan, recipeLayout, List.of());
		assertTrue(overlay.isEmpty());
	}

	@Test
	public void createReturnsEmptyWhenNoGhostEntriesExist() {
		BookmarkRecipeOverlayPlan plan = BookmarkRecipeOverlayPlan
			.fromHotkeyAction(BookmarkHotkeyAction.OVERLAY_RECIPE, OptionalInt.empty())
			.orElseThrow();
		IRecipeSlotView emptyInputSlot = createEmptyInputSlot();
		IRecipeLayoutDrawable<?> recipeLayout = createRecipeLayout(RecipeTypes.CRAFTING, List.of(emptyInputSlot));

		Optional<BookmarkGhostOverlay> overlay = BookmarkGhostOverlay.create(plan, recipeLayout, List.of());
		assertTrue(overlay.isEmpty());
	}

	@Test
	public void inputHandlerDelegatesParentContainerScreenToActivator() {
		IRecipeLayoutDrawable<?> recipeLayout = createRecipeLayout(RecipeTypes.CRAFTING, List.of());
		AtomicBoolean activatorCalled = new AtomicBoolean(false);
		AtomicBoolean activatedCallback = new AtomicBoolean(false);
		RecipeGhostOverlayInputHandler handler = new RecipeGhostOverlayInputHandler(
			recipeLayout,
			(x, y) -> true,
			screen -> null,
			screen -> activatedCallback.set(true),
			(input, layout, containerScreen, onActivated) -> {
				activatorCalled.set(true);
				assertSame(recipeLayout, layout);
				assertNull(containerScreen);
				onActivated.run();
				return false;
			}
		);

		IJeiKeyMapping overlayKey = (IJeiKeyMapping) Proxy.newProxyInstance(
			IJeiKeyMapping.class.getClassLoader(),
			new Class<?>[]{IJeiKeyMapping.class},
			(proxy, method, args) -> switch (method.getName()) {
				case "isActiveAndMatches", "matchesIgnoringModifiers" -> true;
				default -> false;
			}
		);
		IInternalKeyMappings keyMappings = (IInternalKeyMappings) Proxy.newProxyInstance(
			IInternalKeyMappings.class.getClassLoader(),
			new Class<?>[]{IInternalKeyMappings.class},
			(proxy, method, args) -> "getOverlayRecipe".equals(method.getName()) ? overlayKey : null
		);
		UserInput input = new UserInput(InputConstants.UNKNOWN, 10, 10, 0, InputType.SIMULATE);

		var result = handler.handleUserInput(null, input, keyMappings);
		assertTrue(activatorCalled.get());
		assertTrue(activatedCallback.get());
		assertTrue(result.isEmpty());
	}

	private static IRecipeSlotView createEmptyInputSlot() {
		return (IRecipeSlotView) Proxy.newProxyInstance(
			IRecipeSlotView.class.getClassLoader(),
			new Class<?>[]{IRecipeSlotView.class},
			(proxy, method, args) -> switch (method.getName()) {
				case "getRole" -> RecipeIngredientRole.INPUT;
				case "getDisplayedItemStack" -> Optional.empty();
				case "isEmpty" -> true;
				default -> null;
			}
		);
	}

	private static IRecipeLayoutDrawable<?> createRecipeLayout(RecipeType<?> recipeType, List<IRecipeSlotView> inputSlots) {
		IRecipeCategory<?> category = (IRecipeCategory<?>) Proxy.newProxyInstance(
			IRecipeCategory.class.getClassLoader(),
			new Class<?>[]{IRecipeCategory.class},
			(proxy, method, args) -> "getRecipeType".equals(method.getName()) ? recipeType : null
		);
		IRecipeSlotsView slotsView = (IRecipeSlotsView) Proxy.newProxyInstance(
			IRecipeSlotsView.class.getClassLoader(),
			new Class<?>[]{IRecipeSlotsView.class},
			(proxy, method, args) -> "getSlotViews".equals(method.getName()) ? inputSlots : List.of()
		);
		return (IRecipeLayoutDrawable<?>) Proxy.newProxyInstance(
			IRecipeLayoutDrawable.class.getClassLoader(),
			new Class<?>[]{IRecipeLayoutDrawable.class},
			(proxy, method, args) -> switch (method.getName()) {
				case "getRecipeCategory" -> category;
				case "getRecipeSlotsView" -> slotsView;
				default -> null;
			}
		);
	}
}

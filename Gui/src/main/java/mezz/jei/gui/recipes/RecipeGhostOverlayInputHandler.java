package mezz.jei.gui.recipes;

import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.common.input.IInternalKeyMappings;
import mezz.jei.gui.bookmarks.hotkeys.BookmarkGhostOverlayActivator;
import mezz.jei.common.input.IInputTarget;
import mezz.jei.common.input.UserInput;
import mezz.jei.common.input.interaction.IInputInteraction;
import mezz.jei.common.input.interaction.InputAction;
import mezz.jei.common.input.interaction.ConsumedInput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;

public class RecipeGhostOverlayInputHandler implements IInputTarget {
	@FunctionalInterface
	public interface Activator {
		boolean activate(UserInput input, IRecipeLayoutDrawable<?> recipeLayout, @Nullable AbstractContainerScreen<?> containerScreen, Runnable onActivated);
	}

	private final IRecipeLayoutDrawable<?> recipeLayout;
	private final BiPredicate<Double, Double> isMouseOver;
	private final Function<Screen, @Nullable AbstractContainerScreen<?>> parentContainerScreen;
	private final Consumer<Screen> onActivated;
	private final Activator activator;

	public RecipeGhostOverlayInputHandler(IRecipeLayoutDrawable<?> recipeLayout, BiPredicate<Double, Double> isMouseOver) {
		this(
			recipeLayout,
			isMouseOver,
			BookmarkGhostOverlayActivator::getCurrentOrParentContainerScreen,
			BookmarkGhostOverlayActivator::closeRecipeGui,
			BookmarkGhostOverlayActivator::activate
		);
	}

	public RecipeGhostOverlayInputHandler(
		IRecipeLayoutDrawable<?> recipeLayout,
		BiPredicate<Double, Double> isMouseOver,
		Function<Screen, @Nullable AbstractContainerScreen<?>> parentContainerScreen,
		Consumer<Screen> onActivated,
		Activator activator
	) {
		this.recipeLayout = recipeLayout;
		this.isMouseOver = isMouseOver;
		this.parentContainerScreen = parentContainerScreen;
		this.onActivated = onActivated;
		this.activator = activator;
	}

	@Override
	public Optional<IInputInteraction> beginInput(Screen screen, UserInput input, IInternalKeyMappings keyBindings) {
		double mouseX = input.getMouseX();
		double mouseY = input.getMouseY();
		if (!BookmarkGhostOverlayActivator.isOverlayRecipeInput(input, keyBindings.getOverlayRecipe()) || !isMouseOver.test(mouseX, mouseY)) {
			return Optional.empty();
		}

		AbstractContainerScreen<?> containerScreen = parentContainerScreen.apply(screen);
		if (activator.activate(input, recipeLayout, containerScreen, () -> onActivated.accept(screen))) {
			if (input.isMouseInput()) {
				return Optional.of(new InputAction(release -> activator.activate(release, recipeLayout, containerScreen, () -> onActivated.accept(screen)))
					.within(isMouseOver::test));
			}
			return Optional.of(ConsumedInput.INSTANCE);
		}
		return Optional.empty();
	}
}

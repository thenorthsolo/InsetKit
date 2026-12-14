package io.github.thenorthsolo.insetkit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.view.View;
import android.widget.FrameLayout;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;

/** Checks that the API reads naturally from Java, where most older View-based apps are written. */
@RunWith(AndroidJUnit4.class)
public class JavaApiTest {

    @Test
    public void applyInsetsFromJava() {
        Activity activity = Robolectric.buildActivity(Activity.class).setup().get();
        FrameLayout parent = new FrameLayout(activity);
        activity.setContentView(parent);
        View view = new View(activity);
        parent.addView(view);

        InsetsHandle handle = InsetKit.applyInsets(view, insets -> {
            insets.padding(InsetTypes.navigationBars().plus(InsetTypes.ime()), Sides.BOTTOM);
            insets.margin(InsetTypes.statusBars(), Sides.TOP);
            insets.setAnimateIme(false);
        });
        ViewCompat.dispatchApplyWindowInsets(view, new WindowInsetsCompat.Builder()
                .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of(0, 0, 0, 48))
                .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, 24, 0, 0))
                .build());

        assertEquals(48, view.getPaddingBottom());
        assertEquals(24, ((FrameLayout.LayoutParams) view.getLayoutParams()).topMargin);
        assertTrue(handle.isActive());
        handle.remove();
        assertEquals(0, view.getPaddingBottom());
    }
}

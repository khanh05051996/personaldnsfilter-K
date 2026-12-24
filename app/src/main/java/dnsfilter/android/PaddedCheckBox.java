package dnsfilter.android;

import android.content.Context;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;

import androidx.appcompat.widget.AppCompatCheckBox;

public class PaddedCheckBox extends AppCompatCheckBox {

	private static int dpAsPx_12 = 0;
	private static int dpAsPx_48 = 0;

	private int convertDpToPx(int padding_in_dp) {
		final float scale = getResources().getDisplayMetrics().density;
		return (int) (padding_in_dp * scale + 0.5f);
	}

	public PaddedCheckBox(Context context) {
		super(context);
		doPadding();
	}

	public PaddedCheckBox(Context context, AttributeSet attrs) {
		super(context, attrs);
		doPadding();
	}

	public PaddedCheckBox(Context context, AttributeSet attrs, int defStyleAttr) {
		super(context, attrs, defStyleAttr);
		doPadding();
	}

	private void doPadding() {
		if (dpAsPx_12 == 0) {
			dpAsPx_12 = convertDpToPx(12);
			dpAsPx_48 = convertDpToPx(48);
		}

		setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
		setMinHeight(dpAsPx_48);
		setGravity(Gravity.CENTER_VERTICAL);
		setPadding(dpAsPx_12, dpAsPx_12, dpAsPx_12, dpAsPx_12);
	}
}

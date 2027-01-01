package git.artdeell.mojo.prefs.screens;

import android.os.Bundle;
import android.widget.TextView;

import androidx.preference.EditTextPreference;

import git.artdeell.mojo.R;

public class LauncherPreferenceJavaFragment extends LauncherPreferenceFragment {

    @Override
    public void onCreatePreferences(Bundle b, String str) {
        addPreferencesFromResource(R.xml.pref_java);

        EditTextPreference editJVMArgs = findPreference("javaArgs");
        if (editJVMArgs != null) {
            editJVMArgs.setOnBindEditTextListener(TextView::setSingleLine);
        }
    }
}

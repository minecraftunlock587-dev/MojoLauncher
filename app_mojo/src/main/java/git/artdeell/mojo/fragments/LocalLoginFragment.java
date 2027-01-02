package git.artdeell.mojo.fragments;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import git.artdeell.mojo.R;
import git.artdeell.mojo.Tools;
import git.artdeell.mojo.extra.ExtraConstants;
import git.artdeell.mojo.extra.ExtraCore;
import git.artdeell.mojo.instances.Instances;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LocalLoginFragment extends Fragment {
    public static final String TAG = "LOCAL_LOGIN_FRAGMENT";

    private final Pattern mUsernameValidationPattern;
    private EditText mUsernameEditText;
    private ActivityResultLauncher<String> mSkinPickerLauncher;

    public LocalLoginFragment(){
        super(R.layout.fragment_local_login);
        mUsernameValidationPattern = Pattern.compile("^[a-zA-Z0-9_]*$");
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mSkinPickerLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                this::saveCustomSkin
        );
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        mUsernameEditText = view.findViewById(R.id.login_edit_email);
        view.findViewById(R.id.login_button).setOnClickListener(v -> {
            if(!checkEditText()) {
                Context context = v.getContext();
                Tools.dialog(context, context.getString(R.string.local_login_bad_username_title), context.getString(R.string.local_login_bad_username_text));
                return;
            }

            ExtraCore.setValue(ExtraConstants.MOJANG_LOGIN_TODO, new String[]{
                    mUsernameEditText.getText().toString(), "" });

            Tools.swapFragment(requireActivity(), MainMenuFragment.class, MainMenuFragment.TAG, null);
        });

        view.findViewById(R.id.change_skin_button).setOnClickListener(v -> {
            mSkinPickerLauncher.launch("image/png");
        });
    }

    private void saveCustomSkin(@Nullable Uri uri) {
        if (uri == null || getContext() == null) return;
        try {
            File packDir = new File(Instances.SHARED_DATA_DIRECTORY, "resourcepacks/CustomSkin");
            File entityDir = new File(packDir, "assets/minecraft/textures/entity");
            if (!entityDir.exists()) entityDir.mkdirs();

            File mcmeta = new File(packDir, "pack.mcmeta");
            String metaJson = "{\"pack\":{\"pack_format\":6,\"description\":\"Custom Steve Skin\"}}";
            try (FileOutputStream fos = new FileOutputStream(mcmeta)) {
                fos.write(metaJson.getBytes(StandardCharsets.UTF_8));
            }

            File steveFile = new File(entityDir, "steve.png");
            try (InputStream in = getContext().getContentResolver().openInputStream(uri);
                 FileOutputStream out = new FileOutputStream(steveFile)) {
                if (in != null) {
                    byte[] buffer = new byte[4096];
                    int bytesRead;
                    while ((bytesRead = in.read(buffer)) != -1) {
                        out.write(buffer, 0, bytesRead);
                    }
                }
            }
            Toast.makeText(getContext(), "Skin Saved! Game mein Resource Packs se 'CustomSkin' ON kar lo.", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            Toast.makeText(getContext(), "Skin save error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private boolean checkEditText(){
        String text = mUsernameEditText.getText().toString();
        Matcher matcher = mUsernameValidationPattern.matcher(text);
        return !(text.isEmpty()
                || text.length() < 3
                || text.length() > 16
                || !matcher.find()
        );
    }
}

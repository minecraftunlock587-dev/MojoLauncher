package git.artdeell.mojo.fragments;

import static git.artdeell.mojo.Tools.openPath;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import git.artdeell.mojo.CustomControlsActivity;
import git.artdeell.mojo.JavaGUILauncherActivity;
import git.artdeell.mojo.R;
import git.artdeell.mojo.Tools;
import git.artdeell.mojo.extra.ExtraConstants;
import git.artdeell.mojo.extra.ExtraCore;
import git.artdeell.mojo.instances.Instance;
import git.artdeell.mojo.instances.Instances;
import git.artdeell.mojo.utils.FileUtils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

public class MainMenuFragment extends Fragment {
    public static final String TAG = "MainMenuFragment";

    private TextView mSelectedLoaderText;
    private Button mDeleteLoaderButton;
    private ActivityResultLauncher<String> mJarPickerLauncher;

    public MainMenuFragment(){
        super(R.layout.fragment_launcher);
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        mJarPickerLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                this::launchJarInstaller
        );
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Button mCustomControlButton = view.findViewById(R.id.custom_control_button);
        Button mOpenDirectoryButton = view.findViewById(R.id.open_files_button);
        Button mPlayButton = view.findViewById(R.id.play_button);
        mSelectedLoaderText = view.findViewById(R.id.selected_loader_text);
        mDeleteLoaderButton = view.findViewById(R.id.delete_loader_button);

        mCustomControlButton.setOnClickListener(v -> startActivity(new Intent(requireContext(), CustomControlsActivity.class)));
        mOpenDirectoryButton.setOnClickListener(v -> openGameDirectory(v.getContext()));

        mPlayButton.setOnClickListener(v -> {
            Instance instance = Instances.loadSelectedInstance();
            if (instance == null) {
                Toast.makeText(requireContext(), "Apna Forge / OptiFine .jar installer select karo", Toast.LENGTH_LONG).show();
                mJarPickerLauncher.launch("*/*");
            } else {
                ExtraCore.setValue(ExtraConstants.LAUNCH_GAME, true);
            }
        });

        mDeleteLoaderButton.setOnClickListener(v -> deleteCurrentLoader());

        updateLoaderUI();
    }

    private void launchJarInstaller(@Nullable Uri uri) {
        if (uri == null || getContext() == null) return;
        try {
            File jarFile = new File(Tools.DIR_CACHE, "custom_installer.jar");
            try (InputStream in = getContext().getContentResolver().openInputStream(uri);
                 FileOutputStream out = new FileOutputStream(jarFile)) {
                if (in != null) {
                    byte[] buffer = new byte[4096];
                    int bytesRead;
                    while ((bytesRead = in.read(buffer)) != -1) {
                        out.write(buffer, 0, bytesRead);
                    }
                }
            }
            Intent intent = new Intent(requireContext(), JavaGUILauncherActivity.class);
            intent.putExtra("modFile", jarFile);
            startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(getContext(), "Installer open error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void deleteCurrentLoader() {
        Instance instance = Instances.loadSelectedInstance();
        if (instance == null) return;
        try {
            if (instance.versionId != null) {
                File versionDir = new File(Tools.DIR_HOME_VERSION, instance.versionId);
                if (versionDir.exists()) {
                    org.apache.commons.io.FileUtils.deleteDirectory(versionDir);
                }
            }
            Instances.removeInstance(instance);
            Toast.makeText(requireContext(), "Loader delete ho gaya! Naya lagane ke liye PLAY dabao.", Toast.LENGTH_SHORT).show();
            updateLoaderUI();
        } catch (IOException e) {
            Toast.makeText(requireContext(), "Delete error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void checkAndAutoSelectInstalledVersion() {
        if (Instances.loadSelectedInstance() != null) return;
        File versionsDir = new File(Tools.DIR_HOME_VERSION);
        File[] dirs = versionsDir.listFiles(File::isDirectory);
        if (dirs == null || dirs.length == 0) return;

        File latestDir = null;
        for (File dir : dirs) {
            File jsonFile = new File(dir, dir.getName() + ".json");
            if (jsonFile.exists()) {
                if (latestDir == null || dir.lastModified() > latestDir.lastModified()) {
                    latestDir = dir;
                }
            }
        }

        if (latestDir != null) {
            String versionId = latestDir.getName();
            try {
                Instances.createInstance(i -> {
                    i.name = versionId;
                    i.versionId = versionId;
                    i.sharedData = true;
                }, versionId);
            } catch (IOException ignored) {}
        }
    }

    private void updateLoaderUI() {
        if (mSelectedLoaderText == null || mDeleteLoaderButton == null) return;
        Instance instance = Instances.loadSelectedInstance();
        if (instance == null) {
            mSelectedLoaderText.setText("No Loader (PLAY dabao .jar ke liye)");
            mDeleteLoaderButton.setVisibility(View.GONE);
        } else {
            mSelectedLoaderText.setText("Loader: " + instance.versionId);
            mDeleteLoaderButton.setVisibility(View.VISIBLE);
        }
    }

    private void openGameDirectory(Context context) {
        Instance instance = Instances.loadSelectedInstance();
        if(instance == null) {
            Toast.makeText(context, R.string.no_instance, Toast.LENGTH_LONG).show();
            return;
        }
        File gameDirectory = instance.getGameDirectory();
        if(FileUtils.ensureDirectorySilently(gameDirectory)) {
            openPath(context, gameDirectory, false);
        } else {
            Toast.makeText(context, R.string.gamedir_open_failed, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        ExtraCore.setValue(ExtraConstants.REFRESH_ACCOUNT_SPINNER, true);
        checkAndAutoSelectInstalledVersion();
        updateLoaderUI();
    }
}

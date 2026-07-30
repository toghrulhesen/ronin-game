package com.westernguys.ronin.util;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Array;

/**
 * Jar-daxili qovluq siyahılama (FileHandle.list()) işləmədiyi üçün (yalnız IDE-də işləyir,
 * paketlənmiş jar-da boş qaytarır), build zamanı yaradılan assets.txt (generateAssetList
 * task-ı ilə) siyahısından faydalanırıq. Bu, həm IDE-də, həm jar-da eyni cür işləyir.
 */
public class AssetIndex {
    private static Array<String> allFiles;

    private static void ensureLoaded() {
        if (allFiles == null) {
            allFiles = new Array<>();
            FileHandle fh = Gdx.files.internal("assets.txt");
            String content = fh.readString();
            String[] lines = content.split("\r?\n");
            for (String line : lines) {
                line = line.trim();
                if (!line.isEmpty()) {
                    allFiles.add(line);
                }
            }
        }
    }

    /**
     * Verilmiş qovluqda (birbaşa, alt-qovluqlar olmadan) olan bütün .png fayllarının
     * tam yolunu, əlifba sırasında qaytarır.
     */
    public static Array<String> pngFilesInFolder(String folderPath) {
        ensureLoaded();
        String prefix = folderPath.endsWith("/") ? folderPath : folderPath + "/";

        Array<String> result = new Array<>();
        for (String f : allFiles) {
            if (f.startsWith(prefix)) {
                String remainder = f.substring(prefix.length());
                boolean isDirectChild = !remainder.contains("/");
                boolean isPng = f.toLowerCase().endsWith(".png");
                if (isDirectChild && isPng) {
                    result.add(f);
                }
            }
        }
        result.sort();
        return result;
    }
}

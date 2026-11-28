package vn.nguyento;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Cập nhật config.yml lên bản mới mà KHÔNG xóa gì: các mục còn thiếu so với config mặc định trong plugin được thêm vào
 * (kèm chú thích), mọi giá trị bạn đã chỉnh được giữ nguyên. Luôn sao lưu config cũ trước khi ghi.
 */
public final class ConfigUpdater {

    public static final class Result {
        /** Các đường dẫn đã được thêm mới. */
        public final List<String> added = new ArrayList<>();
        /** File sao lưu config cũ (null nếu không có thay đổi). */
        public File backup;
        /** Lý do lỗi (null nếu không lỗi). */
        public String error;
    }

    private ConfigUpdater() {}

    public static Result update(NguyenToPlugin plugin) {
        Result r = new Result();
        File file = new File(plugin.getDataFolder(), "config.yml");
        try {
            if (!file.exists()) {
                plugin.saveDefaultConfig();
                r.added.add("(chưa có config.yml nên đã tạo mới từ bản mặc định)");
                return r;
            }
            InputStream in = plugin.getResource("config.yml");
            if (in == null) {
                r.error = "Không tìm thấy config.yml mặc định bên trong plugin.";
                return r;
            }
            YamlConfiguration def;
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                def = YamlConfiguration.loadConfiguration(reader);
            }
            YamlConfiguration user = YamlConfiguration.loadConfiguration(file);

            for (String path : def.getKeys(true)) {
                if (user.contains(path)) continue; // đã có: giữ nguyên giá trị của bạn
                boolean section = def.isConfigurationSection(path);
                if (section) {
                    user.createSection(path);
                } else {
                    user.set(path, def.get(path));
                    r.added.add(path);
                }
                List<String> comments = def.getComments(path);
                if (!comments.isEmpty()) user.setComments(path, comments);
                List<String> inline = def.getInlineComments(path);
                if (!inline.isEmpty()) user.setInlineComments(path, inline);
            }
            if (r.added.isEmpty()) return r;

            String stamp = new SimpleDateFormat("yyyyMMdd-HHmmss").format(new Date());
            File bak = new File(plugin.getDataFolder(), "config.yml.bak-" + stamp);
            Files.copy(file.toPath(), bak.toPath(), StandardCopyOption.REPLACE_EXISTING);
            r.backup = bak;
            user.save(file);
        } catch (Exception ex) {
            r.error = ex.getMessage() == null ? ex.toString() : ex.getMessage();
        }
        return r;
    }
}

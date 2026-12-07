package com.lanshare.ui;
import com.lanshare.models.ClassroomMaterial;
import java.io.File;
import java.util.List;

public class MaterialsGatewayAdapter implements Gateway {

    @FunctionalInterface
    public interface Lister {
        List<ClassroomMaterial> list() throws Exception;
    }

    @FunctionalInterface
    public interface Uploader {
        void upload(File file, String title) throws Exception;
    }

    @FunctionalInterface
    public interface Deleter {
        void delete(String materialId) throws Exception;
    }

    @FunctionalInterface
    public interface Downloader {
        void download(String materialId, File destination) throws Exception;
    }

    private final Lister lister;
    private final Uploader uploader;
    private final Deleter deleter;
    private final Downloader downloader;

    public MaterialsGatewayAdapter(Lister lister, Uploader uploader, Deleter deleter, Downloader downloader) {
        this.lister = lister;
        this.uploader = uploader;
        this.deleter = deleter;
        this.downloader = downloader;
    }

    public static MaterialsGatewayAdapter readOnly(Lister lister, Downloader downloader) {
        return new MaterialsGatewayAdapter(
                lister,
                (file, title) -> {
                    throw new UnsupportedOperationException("Students cannot upload materials.");
                },
                materialId -> {
                    throw new UnsupportedOperationException("Students cannot delete materials.");
                },
                downloader
        );
    }

    @Override
    public List<ClassroomMaterial> listMaterials() throws Exception {
        return lister.list();
    }

    @Override
    public void uploadMaterial(File file, String title) throws Exception {
        uploader.upload(file, title);
    }

    @Override
    public void deleteMaterial(String materialId) throws Exception {
        deleter.delete(materialId);
    }

    @Override
    public void downloadMaterial(String materialId, File destination) throws Exception {
        downloader.download(materialId, destination);
    }

}
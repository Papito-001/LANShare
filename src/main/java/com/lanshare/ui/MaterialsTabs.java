package com.lanshare.ui;
public final class MaterialsTabs {

    private MaterialsTabs() {
    }

    public static MaterialsPanel forInstructor(
            MaterialsGatewayAdapter.Lister lister,
            MaterialsGatewayAdapter.Uploader uploader,
            MaterialsGatewayAdapter.Deleter deleter,
            MaterialsGatewayAdapter.Downloader downloader
    ) {
        return new MaterialsPanel(
                new MaterialsGatewayAdapter(lister, uploader, deleter, downloader),
                true
        );
    }

    public static MaterialsPanel forStudent(
            MaterialsGatewayAdapter.Lister lister,
            MaterialsGatewayAdapter.Downloader downloader
    ) {
        return new MaterialsPanel(
                MaterialsGatewayAdapter.readOnly(lister, downloader),
                false
        );
    }

}
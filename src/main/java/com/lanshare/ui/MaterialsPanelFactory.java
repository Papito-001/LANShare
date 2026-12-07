package com.lanshare.ui;

import com.lanshare.services.MaterialsTransportBridge;

import javax.swing.*;

public final class MaterialsPanelFactory {

    private MaterialsPanelFactory() {
    }

    public static MaterialsPanel instructorPanel(MaterialsTransportBridge.Sender sender, String classroomId) {
        return MaterialsTransportBridge.serviceFor(sender, classroomId).instructorPanel();
    }

    public static MaterialsPanel studentPanel(MaterialsTransportBridge.Sender sender, String classroomId) {
        return MaterialsTransportBridge.serviceFor(sender, classroomId).studentPanel();
    }

    public static void addInstructorTab(JTabbedPane tabs, MaterialsTransportBridge.Sender sender, String classroomId) {
        tabs.addTab("Materials", instructorPanel(sender, classroomId));
    }

    public static void addStudentTab(JTabbedPane tabs, MaterialsTransportBridge.Sender sender, String classroomId) {
        tabs.addTab("Materials", studentPanel(sender, classroomId));
    }

}
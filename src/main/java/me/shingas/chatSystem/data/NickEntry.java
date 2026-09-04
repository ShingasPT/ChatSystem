package me.shingas.chatSystem.data;

public class NickEntry {
    private String nickText;
    private String selectedGradient;

    public NickEntry() {
        this("", "none");
    }

    public NickEntry(String nickText, String selectedGradient) {
        this.nickText = nickText == null ? "" : nickText;
        this.selectedGradient = (selectedGradient == null || selectedGradient.isBlank()) ? "none" : selectedGradient;
    }

    public String getNickText() {
        return nickText == null ? "" : nickText;
    }

    public void setNickText(String nickText) {
        this.nickText = nickText == null ? "" : nickText;
    }

    public String getSelectedGradient() {
        return (selectedGradient == null || selectedGradient.isBlank()) ? "none" : selectedGradient;
    }

    public void setSelectedGradient(String selectedGradient) {
        this.selectedGradient = (selectedGradient == null || selectedGradient.isBlank()) ? "none" : selectedGradient;
    }
}

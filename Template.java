package com.ex.ex;

/**
 * نموذج بيانات القالب
 */
public class Template {

    private String content;
    private int textColor;
    private int textSize;
    private int fontIndex;
    private int bgColor;
    private int bgAlpha;
    private boolean showDateTime;

    public Template() {
        // مطلوب لـ Gson
    }

    public Template(String content, int textColor, int textSize, int fontIndex,
                    int bgColor, int bgAlpha, boolean showDateTime) {
        this.content = content;
        this.textColor = textColor;
        this.textSize = textSize;
        this.fontIndex = fontIndex;
        this.bgColor = bgColor;
        this.bgAlpha = bgAlpha;
        this.showDateTime = showDateTime;
    }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public int getTextColor() { return textColor; }
    public void setTextColor(int textColor) { this.textColor = textColor; }
    public int getTextSize() { return textSize; }
    public void setTextSize(int textSize) { this.textSize = textSize; }
    public int getFontIndex() { return fontIndex; }
    public void setFontIndex(int fontIndex) { this.fontIndex = fontIndex; }
    public int getBgColor() { return bgColor; }
    public void setBgColor(int bgColor) { this.bgColor = bgColor; }
    public int getBgAlpha() { return bgAlpha; }
    public void setBgAlpha(int bgAlpha) { this.bgAlpha = bgAlpha; }
    public boolean isShowDateTime() { return showDateTime; }
    public void setShowDateTime(boolean showDateTime) { this.showDateTime = showDateTime; }
}
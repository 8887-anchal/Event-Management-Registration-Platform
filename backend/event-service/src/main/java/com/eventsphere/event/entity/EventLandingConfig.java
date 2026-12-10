package com.eventsphere.event.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "event_landing_configs")
public class EventLandingConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private Long eventId;

    @Column(nullable = false, length = 40)
    private String templateId = "modern-summit";

    @Column(nullable = false, length = 200)
    private String heroTitle;

    @Column(length = 400)
    private String heroSubtitle;

    @Column(columnDefinition = "TEXT")
    private String heroDescription;

    @Column(columnDefinition = "TEXT")
    private String highlightsJson;

    @Column(nullable = false, length = 20)
    private String primaryColor = "#4f46e5";

    @Column(nullable = false, length = 20)
    private String accentColor = "#06b6d4";

    @Column(nullable = false, length = 20)
    private String backgroundColor = "#ffffff";

    @Column(nullable = false, length = 20)
    private String textColor = "#0f172a";

    @Column(nullable = false, length = 60)
    private String fontFamily = "Inter";

    @Column(length = 500)
    private String customBannerUrl;

    @Column(columnDefinition = "LONGTEXT")
    private String sectionsJson;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getEventId() { return eventId; }
    public void setEventId(Long eventId) { this.eventId = eventId; }

    public String getTemplateId() { return templateId; }
    public void setTemplateId(String templateId) { this.templateId = templateId; }

    public String getHeroTitle() { return heroTitle; }
    public void setHeroTitle(String heroTitle) { this.heroTitle = heroTitle; }

    public String getHeroSubtitle() { return heroSubtitle; }
    public void setHeroSubtitle(String heroSubtitle) { this.heroSubtitle = heroSubtitle; }

    public String getHeroDescription() { return heroDescription; }
    public void setHeroDescription(String heroDescription) { this.heroDescription = heroDescription; }

    public String getHighlightsJson() { return highlightsJson; }
    public void setHighlightsJson(String highlightsJson) { this.highlightsJson = highlightsJson; }

    public String getPrimaryColor() { return primaryColor; }
    public void setPrimaryColor(String primaryColor) { this.primaryColor = primaryColor; }

    public String getAccentColor() { return accentColor; }
    public void setAccentColor(String accentColor) { this.accentColor = accentColor; }

    public String getBackgroundColor() { return backgroundColor; }
    public void setBackgroundColor(String backgroundColor) { this.backgroundColor = backgroundColor; }

    public String getTextColor() { return textColor; }
    public void setTextColor(String textColor) { this.textColor = textColor; }

    public String getFontFamily() { return fontFamily; }
    public void setFontFamily(String fontFamily) { this.fontFamily = fontFamily; }

    public String getCustomBannerUrl() { return customBannerUrl; }
    public void setCustomBannerUrl(String customBannerUrl) { this.customBannerUrl = customBannerUrl; }

    public String getSectionsJson() { return sectionsJson; }
    public void setSectionsJson(String sectionsJson) { this.sectionsJson = sectionsJson; }
}

package com.example.recipediscovery.model;

public class SiteSettings {
    private String bannerTitle = "Bếp riêng của bạn";
    private String bannerSubtitle = "Lưu công thức, gom vào bộ sưu tập riêng và chia sẻ món ngon vào Vòng Bếp thân thiết.";
    private String bannerImageUrl = "";
    private String circleBannerTitle = "Vòng Bếp thân thiết";
    private String circleBannerSubtitle = "Mỗi Vòng Bếp là một group riêng có link mời, thành viên, công thức chia sẻ, bình luận và đánh giá.";
    private String logoUrl = "/favicon.svg";

    public String getBannerTitle() { return bannerTitle; }
    public void setBannerTitle(String bannerTitle) { this.bannerTitle = bannerTitle; }

    public String getBannerSubtitle() { return bannerSubtitle; }
    public void setBannerSubtitle(String bannerSubtitle) { this.bannerSubtitle = bannerSubtitle; }

    public String getBannerImageUrl() { return bannerImageUrl; }
    public void setBannerImageUrl(String bannerImageUrl) { this.bannerImageUrl = bannerImageUrl; }

    public String getCircleBannerTitle() { return circleBannerTitle; }
    public void setCircleBannerTitle(String circleBannerTitle) { this.circleBannerTitle = circleBannerTitle; }

    public String getCircleBannerSubtitle() { return circleBannerSubtitle; }
    public void setCircleBannerSubtitle(String circleBannerSubtitle) { this.circleBannerSubtitle = circleBannerSubtitle; }

    public String getLogoUrl() { return logoUrl; }
    public void setLogoUrl(String logoUrl) { this.logoUrl = logoUrl; }
}

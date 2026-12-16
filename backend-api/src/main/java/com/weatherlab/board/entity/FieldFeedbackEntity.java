package com.weatherlab.board.entity;

import com.weatherlab.board.enums.FeedbackVerdict;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "field_feedbacks")
public class FieldFeedbackEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "forecast_id", nullable = false)
    private Long forecastId;

    @Column(name = "author_name", nullable = false, length = 40)
    private String authorName;

    @Column(name = "voter_hash", length = 128)
    private String voterHash;

    @Column(name = "spot_label", nullable = false, length = 60)
    private String spotLabel;

    @Enumerated(EnumType.STRING)
    @Column(name = "verdict", nullable = false, length = 16)
    private FeedbackVerdict verdict;

    @Column(name = "prediction_pick", length = 8)
    private String predictionPick;

    @Column(name = "note", nullable = false, length = 300)
    private String note;

    @Column(name = "recorded_at_utc", nullable = false, updatable = false)
    private Instant recordedAtUtc;

    @PrePersist
    protected void onCreate() {
        if (recordedAtUtc == null) {
            recordedAtUtc = Instant.now();
        }
        if (authorName == null || authorName.isBlank()) {
            authorName = "동네 주민";
        }
        if (spotLabel == null || spotLabel.isBlank()) {
            spotLabel = "현장";
        }
    }

    // Getters & Setters
    public Long getId() { return id; }
    public Long getForecastId() { return forecastId; }
    public void setForecastId(Long forecastId) { this.forecastId = forecastId; }
    public String getAuthorName() { return authorName; }
    public void setAuthorName(String authorName) { this.authorName = authorName; }
    public String getVoterHash() { return voterHash; }
    public void setVoterHash(String voterHash) { this.voterHash = voterHash; }
    public String getSpotLabel() { return spotLabel; }
    public void setSpotLabel(String spotLabel) { this.spotLabel = spotLabel; }
    public FeedbackVerdict getVerdict() { return verdict; }
    public void setVerdict(FeedbackVerdict verdict) { this.verdict = verdict; }
    public String getPredictionPick() { return predictionPick; }
    public void setPredictionPick(String predictionPick) { this.predictionPick = predictionPick; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public Instant getRecordedAtUtc() { return recordedAtUtc; }
    public void setRecordedAtUtc(Instant recordedAtUtc) { this.recordedAtUtc = recordedAtUtc; }
}
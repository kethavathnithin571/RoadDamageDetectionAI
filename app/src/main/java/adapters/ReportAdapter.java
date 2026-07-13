package com.example.roaddamagedetectionai.adapters;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.roaddamagedetectionai.R;
import com.example.roaddamagedetectionai.Report;
import java.io.File;
import java.util.List;

public class ReportAdapter extends RecyclerView.Adapter<ReportAdapter.ReportViewHolder> {

    private final Context context;
    private List<Report> reportList;

    public ReportAdapter(Context context, List<Report> reportList) {
        this.context = context;
        this.reportList = reportList;
    }

    public void updateData(List<Report> newList) {
        this.reportList = newList;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ReportViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_report, parent, false);
        return new ReportViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ReportViewHolder holder, int position) {
        Report report = reportList.get(position);

        holder.txtType.setText(report.getDamageType());
        holder.txtSeverity.setText("Severity: " + report.getSeverity());
        holder.txtConfidence.setText(String.format("Confidence: %.1f%%", report.getConfidence() * 100));

        // Safely load the local file
        File imgFile = new File(report.getImageUri());
        if (imgFile.exists()) {
            Bitmap myBitmap = BitmapFactory.decodeFile(imgFile.getAbsolutePath());
            holder.imgReport.setImageBitmap(myBitmap);
        } else {
            holder.imgReport.setImageResource(android.R.drawable.ic_menu_gallery);
        }
    }

    @Override
    public int getItemCount() {
        return reportList != null ? reportList.size() : 0;
    }

    static class ReportViewHolder extends RecyclerView.ViewHolder {
        ImageView imgReport;
        TextView txtType, txtSeverity, txtConfidence, txtDate;

        public ReportViewHolder(@NonNull View itemView) {
            super(itemView);
            imgReport = itemView.findViewById(R.id.imgReport);
            txtType = itemView.findViewById(R.id.txtDamageType);
            txtSeverity = itemView.findViewById(R.id.txtSeverity);
            txtConfidence = itemView.findViewById(R.id.txtConfidence);
            txtDate = itemView.findViewById(R.id.txtDate);
        }
    }
}
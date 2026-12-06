package com.example.libertieseventsapp;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.InputType;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Toast;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ServerValue;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SurveyFragment extends Fragment {

    private ListView listSurveys;

    private final List<String> surveyTitles = new ArrayList<>();
    private final List<String> surveyIds = new ArrayList<>();

    private ArrayAdapter<String> adapter;

    private DatabaseReference surveysRef;
    private DatabaseReference responsesRef;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(
                R.layout.fragment_surveys,
                container,
                false
        );

        listSurveys = view.findViewById(R.id.listSurveys);

        adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_list_item_1,
                surveyTitles
        );

        listSurveys.setAdapter(adapter);

        FirebaseDatabase database = FirebaseDatabase.getInstance(
                "https://libertieseventsapp-default-rtdb.europe-west1.firebasedatabase.app"
        );

        surveysRef = database.getReference("surveys");
        responsesRef = database.getReference("surveyResponses");

        listSurveys.setOnItemClickListener((parent, row, position, id) -> {

            if (position < surveyIds.size()) {
                showSurveyDialog(surveyIds.get(position));
            }
        });

        loadSurveys();

        return view;
    }

    private void loadSurveys() {

        surveysRef.addValueEventListener(new ValueEventListener() {

            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {

                if (!isAdded()) {
                    return;
                }

                surveyTitles.clear();
                surveyIds.clear();

                for (DataSnapshot child : snapshot.getChildren()) {

                    Boolean active = child.child("active").getValue(Boolean.class);

                    if (active == null || active) {

                        String title = child.child("title").getValue(String.class);

                        if (title == null) {
                            title = "Community Survey";
                        }

                        surveyIds.add(child.getKey());
                        surveyTitles.add(title);
                    }
                }

                if (surveyTitles.isEmpty()) {
                    surveyTitles.add("No active surveys are available.");
                }

                adapter.notifyDataSetChanged();
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {

                if (isAdded()) {
                    Toast.makeText(
                            requireContext(),
                            "Could not load surveys: " + error.getMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                }
            }
        });
    }

    private void showSurveyDialog(String surveyId) {

        surveysRef.child(surveyId).get()
                .addOnSuccessListener(snapshot -> {

                    if (!isAdded()) {
                        return;
                    }

                    String title = snapshot.child("title")
                            .getValue(String.class);

                    String question = snapshot.child("question")
                            .getValue(String.class);

                    if (question == null) {
                        question = "Please enter your response.";
                    }

                    EditText answerInput = new EditText(requireContext());

                    answerInput.setHint("Your answer");
                    answerInput.setInputType(InputType.TYPE_CLASS_TEXT
                            | InputType.TYPE_TEXT_FLAG_MULTI_LINE);

                    new AlertDialog.Builder(requireContext())
                            .setTitle(title == null ? "Community Survey" : title)
                            .setMessage(question)
                            .setView(answerInput)
                            .setPositiveButton("Submit", (dialog, which) -> {

                                String answer = answerInput.getText()
                                        .toString().trim();

                                if (answer.isEmpty()) {
                                    Toast.makeText(
                                            requireContext(),
                                            "Please enter an answer.",
                                            Toast.LENGTH_SHORT
                                    ).show();
                                    return;
                                }

                                submitResponse(surveyId, answer);
                            })
                            .setNegativeButton("Cancel", null)
                            .show();
                })
                .addOnFailureListener(error -> {

                    if (isAdded()) {
                        Toast.makeText(
                                requireContext(),
                                "Could not open survey.",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                });
    }

    private void submitResponse(String surveyId, String answer) {

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

        if (user == null) {
            Toast.makeText(
                    requireContext(),
                    "Please log in to submit a survey.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        Map<String, Object> response = new HashMap<>();

        response.put("answer", answer);
        response.put("submittedAt", ServerValue.TIMESTAMP);

        responsesRef.child(surveyId)
                .child(user.getUid())
                .setValue(response)
                .addOnSuccessListener(unused -> {

                    if (isAdded()) {
                        Toast.makeText(
                                requireContext(),
                                "Survey response submitted.",
                                Toast.LENGTH_LONG
                        ).show();
                    }
                })
                .addOnFailureListener(error -> {

                    if (isAdded()) {
                        Toast.makeText(
                                requireContext(),
                                "Submission failed: " + error.getMessage(),
                                Toast.LENGTH_LONG
                        ).show();
                    }
                });
    }
}
package com.example.ui.auth;

import android.app.Activity;
import android.content.Context;
import android.os.CancellationSignal;
import android.util.Log;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.credentials.ClearCredentialStateRequest;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.ClearCredentialException;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;
import com.example.R;
import com.google.android.libraries.identity.googleid.GetGoogleIdOption;
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.GoogleAuthProvider;
import java.util.concurrent.Executor;

public final class GoogleSignInHelper {

  private static final String AUTH_TAG = "Auth";

  public interface AuthCallback {
    void onSuccess();

    void onCancelled();

    void onError(String message);
  }

  private GoogleSignInHelper() {}

  public static void attemptAutoSignIn(
      Context context, CredentialManager credentialManager, AuthCallback callback) {
    if (FirebaseAuth.getInstance().getCurrentUser() != null) {
      callback.onSuccess();
      return;
    }

    String clientId;
    try {
      clientId = context.getString(R.string.default_web_client_id);
    } catch (Exception e) {
      callback.onCancelled();
      return;
    }

    GetGoogleIdOption googleIdOption =
        new GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build();

    GetCredentialRequest request =
        new GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build();

    Executor executor = ContextCompat.getMainExecutor(context);
    credentialManager.getCredentialAsync(
        context,
        request,
        new CancellationSignal(),
        executor,
        new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
          @Override
          public void onResult(@NonNull GetCredentialResponse response) {
            handleCredential(response.getCredential(), callback);
          }

          @Override
          public void onError(@NonNull GetCredentialException e) {
            callback.onCancelled();
          }
        });
  }

  public static void signInWithGoogle(
      Activity activity, CredentialManager credentialManager, AuthCallback callback) {
    String clientId;
    try {
      clientId = activity.getString(R.string.default_web_client_id);
    } catch (Exception e) {
      callback.onError("Google Sign-In configuration missing: default_web_client_id not found");
      return;
    }

    GetSignInWithGoogleOption signInOption =
        new GetSignInWithGoogleOption.Builder(clientId).build();

    GetCredentialRequest request =
        new GetCredentialRequest.Builder().addCredentialOption(signInOption).build();

    Executor executor = ContextCompat.getMainExecutor(activity);
    credentialManager.getCredentialAsync(
        activity,
        request,
        new CancellationSignal(),
        executor,
        new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
          @Override
          public void onResult(@NonNull GetCredentialResponse response) {
            handleCredential(response.getCredential(), callback);
          }

          @Override
          public void onError(@NonNull GetCredentialException e) {
            if (e instanceof GetCredentialCancellationException) {
              Log.w(AUTH_TAG, "Google Sign-In flow cancelled or dismissed: " + e.getMessage(), e);
              callback.onCancelled();
            } else {
              Log.e(AUTH_TAG, "Google Sign-In failed", e);
              String msg = e.getLocalizedMessage();
              callback.onError(msg != null ? msg : "Sign in failed. Please try again.");
            }
          }
        });
  }

  private static void handleCredential(Credential cred, AuthCallback callback) {
    if (cred instanceof CustomCredential
        && GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(cred.getType())) {
      try {
        String idToken = GoogleIdTokenCredential.createFrom(cred.getData()).getIdToken();
        FirebaseAuth.getInstance()
            .signInWithCredential(GoogleAuthProvider.getCredential(idToken, null))
            .addOnSuccessListener(authResult -> callback.onSuccess())
            .addOnFailureListener(
                e -> {
                  Log.e(AUTH_TAG, "Firebase auth failed", e);
                  String msg = e.getLocalizedMessage();
                  callback.onError(msg != null ? msg : "Firebase authentication failed.");
                });
      } catch (Exception e) {
        Log.e(AUTH_TAG, "Failed to parse Google ID token", e);
        callback.onError("Failed to read Google account credentials.");
      }
    } else {
      callback.onError("Unexpected credential type returned by Google Sign-In.");
    }
  }

  public static void signOut(
      Context context, CredentialManager credentialManager, Runnable onComplete) {
    Executor executor = ContextCompat.getMainExecutor(context);
    credentialManager.clearCredentialStateAsync(
        new ClearCredentialStateRequest(),
        new CancellationSignal(),
        executor,
        new CredentialManagerCallback<Void, ClearCredentialException>() {
          @Override
          public void onResult(@NonNull Void result) {
            FirebaseAuth.getInstance().signOut();
            onComplete.run();
          }

          @Override
          public void onError(@NonNull ClearCredentialException e) {
            Log.w(AUTH_TAG, "Failed to clear credential state: " + e.getMessage());
            FirebaseAuth.getInstance().signOut();
            onComplete.run();
          }
        });
  }
}

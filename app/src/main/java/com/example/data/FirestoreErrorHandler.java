package com.example.data;

import android.util.Log;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserInfo;
import com.google.firebase.firestore.FirebaseFirestoreException;
import java.util.concurrent.CancellationException;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public final class FirestoreErrorHandler {

  public enum OperationType {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write");

    public final String value;

    OperationType(String value) {
      this.value = value;
    }
  }

  private FirestoreErrorHandler() {}

  public static String handleFirestoreError(
      Throwable exception, OperationType operationType, String path) {
    Throwable rootError = findRootError(exception);
    FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();

    JSONArray providerInfoArray = new JSONArray();
    if (currentUser != null) {
      for (UserInfo provider : currentUser.getProviderData()) {
        try {
          JSONObject p = new JSONObject();
          p.put("providerId", provider.getProviderId());
          p.put("email", provider.getEmail());
          providerInfoArray.put(p);
        } catch (JSONException ignored) {
        }
      }
    }

    JSONObject authInfoJson = new JSONObject();
    try {
      authInfoJson.put("userId", currentUser != null ? currentUser.getUid() : JSONObject.NULL);
      authInfoJson.put("email", currentUser != null ? currentUser.getEmail() : JSONObject.NULL);
      authInfoJson.put(
          "emailVerified",
          currentUser != null ? currentUser.isEmailVerified() : JSONObject.NULL);
      authInfoJson.put(
          "tenantId", currentUser != null ? currentUser.getTenantId() : JSONObject.NULL);
      authInfoJson.put("providerInfo", providerInfoArray);
    } catch (JSONException ignored) {
    }

    JSONObject errorInfoJson = new JSONObject();
    try {
      String msg = rootError.getMessage();
      errorInfoJson.put("error", msg != null ? msg : rootError.toString());
      errorInfoJson.put("operationType", operationType.value);
      errorInfoJson.put("path", path != null ? path : JSONObject.NULL);
      errorInfoJson.put("authInfo", authInfoJson);
    } catch (JSONException ignored) {
    }

    String jsonString = errorInfoJson.toString();
    Log.e("FirestoreError", "Firestore Error: " + jsonString);
    return jsonString;
  }

  private static Throwable findRootError(Throwable exception) {
    Throwable current = exception;
    Throwable nonCancel = null;
    while (current != null) {
      if (current instanceof FirebaseFirestoreException) {
        return current;
      }
      if (!(current instanceof CancellationException) && nonCancel == null) {
        nonCancel = current;
      }
      current = current.getCause();
    }
    return nonCancel != null ? nonCancel : exception;
  }
}

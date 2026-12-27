package com.receparslan.basicsocialmedia.views

import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.gms.tasks.Task
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import com.google.firebase.storage.StorageReference
import com.receparslan.basicsocialmedia.R
import com.receparslan.basicsocialmedia.databinding.ActivityPostBinding
import com.receparslan.basicsocialmedia.helpers.Internet
import com.receparslan.basicsocialmedia.models.Post
import com.squareup.picasso.Picasso
import java.util.UUID

class PostActivity : AppCompatActivity() {

    private lateinit var binding: ActivityPostBinding // ViewBinding

    // Firebase
    private lateinit var firebaseFirestore: FirebaseFirestore
    private lateinit var storageReference: StorageReference
    private lateinit var user: FirebaseUser

    // Views
    private lateinit var selectedImageView: ImageView
    private lateinit var commentEditText: EditText

    // Initialize Post object to store post data
    private var post = Post()

    private var isUploading = false

    // Activity Result Launcher for picking media
    private val pickMediaLauncher =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                showSelectedImage(uri)
                post.imageUri = uri
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The app always uses the light theme, so keep the system bar icons dark
        enableEdgeToEdge(SystemBarStyle.light(Color.TRANSPARENT, Color.BLACK), SystemBarStyle.light(Color.TRANSPARENT, Color.BLACK))
        binding = ActivityPostBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Initialize views
        selectedImageView = binding.selectedImageView
        commentEditText = binding.commentEditText

        // Set click listeners for views
        selectedImageView.setOnClickListener { selectImageFromGallery() }
        binding.uploadButton.setOnClickListener(::uploadPost)

        Internet.checkConnection(this) // Check internet connection

        // Initialize Firebase
        firebaseFirestore = FirebaseFirestore.getInstance()
        storageReference = FirebaseStorage.getInstance().reference
        Firebase.auth.currentUser?.let { user = it }

        // Restore the selected image and the running upload after the screen rotates
        if (savedInstanceState != null) {
            savedInstanceState.getString(KEY_IMAGE_URI)?.toUri()?.let {
                showSelectedImage(it)
                post.imageUri = it
            }

            if (savedInstanceState.getBoolean(KEY_UPLOADING))
                runningUpload?.let { followUpload(it) }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        post.imageUri?.let { outState.putString(KEY_IMAGE_URI, it.toString()) }
        outState.putBoolean(KEY_UPLOADING, isUploading)
    }

    // Function to select image from gallery
    private fun selectImageFromGallery() {
        pickMediaLauncher.launch(
            PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly)
                .build()
        )
    }

    // Function to show the selected image, large images are scaled down to the screen size
    private fun showSelectedImage(imageUri: Uri) {
        val metrics = resources.displayMetrics
        Picasso.get().load(imageUri).noPlaceholder().resize(metrics.widthPixels, metrics.heightPixels).centerInside().onlyScaleDown().into(selectedImageView)
    }

    private fun uploadPost(view: View) {
        // Do not start the upload without an internet connection
        if (!Internet.checkConnection(this))
            return

        // Set comment to post object
        post.comment = commentEditText.text.toString()

        // Check if image is selected
        if (post.imageUri == null && post.comment.isNullOrEmpty()) {
            Snackbar.make(view, "Please select an image or write a comment!", Snackbar.LENGTH_LONG)
                .setAction("Ok", null).show()
            return
        }

        // Create a map to store post data
        val postData = HashMap<String, Any>()
        user.displayName?.let { postData["displayName"] = it }
        user.email?.let { postData["email"] = it }
        post.comment?.let { postData["comment"] = it }
        postData["date"] = FieldValue.serverTimestamp()

        val posts = firebaseFirestore.collection("Posts")

        // Upload the image first if one is selected, then save the post data to Firestore
        val upload = post.imageUri?.let { imageUri ->
            uploadImage(imageUri).onSuccessTask { uri ->
                postData["imageUrl"] = uri.toString() // Set image URL to post data
                posts.add(postData)
            }
        } ?: posts.add(postData)

        runningUpload = upload
        upload.addOnCompleteListener {
            if (runningUpload == upload)
                runningUpload = null
        }
        followUpload(upload)
    }

    // Function to upload the image to Firebase Storage and get its download URL
    private fun uploadImage(imageUri: Uri): Task<Uri> {
        val imageReference = storageReference.child("images/" + UUID.randomUUID() + ".jpg")

        // Save the owner with the image, so that the Storage rules can check it
        val metadata = StorageMetadata.Builder().setCustomMetadata("owner", user.uid).build()

        // onSuccessTask of an upload does not pass on failures, so use continueWithTask here
        return imageReference.putFile(imageUri, metadata).continueWithTask { task ->
            task.exception?.let { throw it }
            imageReference.downloadUrl
        }
    }

    // Function to keep the upload button disabled until the upload is completed
    private fun followUpload(upload: Task<DocumentReference>) {
        isUploading = true
        binding.uploadButton.isEnabled = false

        upload.addOnCompleteListener { task ->
            // The page is recreated, the new page follows the upload
            if (isDestroyed && !isFinishing)
                return@addOnCompleteListener

            isUploading = false
            if (task.isSuccessful) {
                Toast.makeText(this, "Post uploaded successfully.", Toast.LENGTH_SHORT).show()

                // Return to the home page if the user is still on this page
                if (!isFinishing) {
                    val intent = Intent(this, MainActivity::class.java)
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    startActivity(intent)
                }
            } else {
                binding.uploadButton.isEnabled = true
                Toast.makeText(this, "Failed to upload post.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    companion object {
        // Keys to keep the state when the screen rotates
        private const val KEY_IMAGE_URI = "imageUri"
        private const val KEY_UPLOADING = "uploading"

        // Running upload, static so that it can be followed after the screen rotates
        private var runningUpload: Task<DocumentReference>? = null
    }
}

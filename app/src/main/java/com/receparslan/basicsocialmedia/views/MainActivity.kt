package com.receparslan.basicsocialmedia.views

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.widget.EditText
import android.widget.Toast
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.firestore
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import com.receparslan.basicsocialmedia.R
import com.receparslan.basicsocialmedia.adapter.RecyclerAdapter
import com.receparslan.basicsocialmedia.databinding.ActivityMainBinding
import com.receparslan.basicsocialmedia.helpers.Internet
import com.receparslan.basicsocialmedia.models.Post

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding // ViewBinding

    private val postArraylist = ArrayList<Post>() // ArrayList<Post> for Post model

    private lateinit var recyclerView: RecyclerView // RecyclerView for Post

    // ExtendedFloatingActionButton for UI
    private lateinit var moreEFAB: ExtendedFloatingActionButton
    private lateinit var logoutEFAB: ExtendedFloatingActionButton
    private lateinit var deleteAccountEFAB: ExtendedFloatingActionButton
    private lateinit var addPostEFAB: ExtendedFloatingActionButton

    // Firebase
    private lateinit var auth: FirebaseAuth
    private lateinit var user: FirebaseUser
    private lateinit var firebaseFirestore: FirebaseFirestore
    private var postsListener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The app always uses the light theme, so keep the system bar icons dark
        enableEdgeToEdge(SystemBarStyle.light(Color.TRANSPARENT, Color.BLACK), SystemBarStyle.light(Color.TRANSPARENT, Color.BLACK))
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        // Initialize the views
        moreEFAB = binding.moreEFAB
        logoutEFAB = binding.logoutEFAB
        deleteAccountEFAB = binding.deleteAccountEFAB
        addPostEFAB = binding.addPostEFAB

        // Set the layout for the first time
        moreEFAB.shrink()
        logoutEFAB.hide()
        logoutEFAB.shrink()
        deleteAccountEFAB.hide()
        deleteAccountEFAB.shrink()
        addPostEFAB.hide()
        addPostEFAB.shrink()

        // Set the click listeners for the ExtendedFloatingActionButton
        addPostEFAB.setOnClickListener { addPost() }
        deleteAccountEFAB.setOnClickListener { deleteAccount() }
        logoutEFAB.setOnClickListener { logout() }
        moreEFAB.setOnClickListener { setMoreEFAB() }

        Internet.checkConnection(this) // Check internet connection

        // Firebase
        auth = Firebase.auth
        firebaseFirestore = Firebase.firestore

        // Check if the user is logged in
        if (auth.currentUser == null) {
            val intent = Intent(this, LoginActivity::class.java)
            startActivity(intent)
            finish()
        } else {
            user = auth.currentUser!! // Get current user

            recyclerView = binding.recyclerView
            recyclerView.adapter = RecyclerAdapter(postArraylist)
            recyclerView.layoutManager = LinearLayoutManager(this)
        }
    }

    override fun onStart() {
        super.onStart()
        if (auth.currentUser != null)
            getData() // Listen to the posts while the page is visible
    }

    override fun onStop() {
        super.onStop()
        postsListener?.remove()
        postsListener = null
    }

    // Function to add post
    private fun addPost() {
        val intent = Intent(this, PostActivity::class.java)
        startActivity(intent)
    }

    // Function to delete account
    private fun deleteAccount() {
        // Create an EditText to get the password from the user for re-authentication
        val passwordEditText = EditText(this)
        passwordEditText.hint = "Confirm Password"
        passwordEditText.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        passwordEditText.textAlignment = EditText.TEXT_ALIGNMENT_CENTER

        // Create an AlertDialog to confirm the deletion of the account
        AlertDialog.Builder(this)
            .setTitle("Delete Account")
            .setMessage("Are you sure you want to delete your account?")
            .setView(passwordEditText)
            .setPositiveButton("Yes") { dialog, _ ->
                val email = user.email!!
                val password = passwordEditText.text.toString()

                // Firebase throws an exception if the password is empty
                if (password.isEmpty()) {
                    Toast.makeText(this, "Password cannot be empty", Toast.LENGTH_LONG).show()
                    return@setPositiveButton
                }

                // Check if the password is correct and re-authenticate the user
                user.reauthenticate(EmailAuthProvider.getCredential(email, password)).addOnSuccessListener {
                    // Delete the user only after all the user's posts are deleted
                    deletePosts(email).onSuccessTask { user.delete() }.addOnSuccessListener {
                        Toast.makeText(this, "Account deleted successfully", Toast.LENGTH_LONG).show()

                        // Redirect user to the login page and close the other pages
                        val intent = Intent(this, LoginActivity::class.java)
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        startActivity(intent)
                    }.addOnFailureListener {
                        Toast.makeText(this, "Account could not be deleted. Please try again.", Toast.LENGTH_LONG).show()
                    }
                }.addOnFailureListener {
                    // Show a toast message if the password is incorrect or the server cannot be reached
                    val message = if (it is FirebaseAuthInvalidCredentialsException) "Incorrect password" else "Account could not be deleted. Please try again."
                    Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                }
                dialog.dismiss()
            }.setNegativeButton("No") { dialog, _ ->
                dialog.dismiss()
            }.show()
    }

    // Function to delete all posts of the user with their images
    private fun deletePosts(email: String): Task<Void> {
        return firebaseFirestore.collection("Posts").whereEqualTo("email", email).get(Source.SERVER).onSuccessTask { posts ->
            Tasks.whenAll(posts.documents.map { post ->
                deleteImage(post.getString("imageUrl")).onSuccessTask { post.reference.delete() }
            })
        }
    }

    // Function to delete the image of a post, a missing image is not an error
    private fun deleteImage(imageUrl: String?): Task<Void> {
        if (imageUrl == null)
            return Tasks.forResult(null)

        return FirebaseStorage.getInstance().getReferenceFromUrl(imageUrl).delete().continueWithTask { task ->
            val exception = task.exception
            if (exception is StorageException && exception.errorCode == StorageException.ERROR_OBJECT_NOT_FOUND)
                Tasks.forResult(null)
            else
                task
        }
    }

    // Function to log out
    private fun logout() {
        auth.signOut() // Sign out the user

        // Redirect user to the login page
        val intent = Intent(this, LoginActivity::class.java)
        startActivity(intent)
        finish()
    }

    // Function to set moreEFAB
    private fun setMoreEFAB() {
        if (moreEFAB.isExtended) {
            moreEFAB.shrink()
            moreEFAB.icon = AppCompatResources.getDrawable(this, android.R.drawable.ic_input_add)
            logoutEFAB.hide()
            logoutEFAB.shrink()
            deleteAccountEFAB.hide()
            deleteAccountEFAB.shrink()
            addPostEFAB.hide()
            addPostEFAB.shrink()
        } else {
            moreEFAB.extend()
            moreEFAB.icon = AppCompatResources.getDrawable(this, android.R.drawable.ic_delete)
            logoutEFAB.show()
            logoutEFAB.extend()
            deleteAccountEFAB.show()
            deleteAccountEFAB.extend()
            addPostEFAB.show()
            addPostEFAB.extend()
        }
    }

    // Function to inform the user that the posts cannot be loaded
    private fun showPostsError() {
        // The posts are also closed while logging out, this is not an error for the user
        if (isFinishing || isDestroyed || auth.currentUser == null)
            return

        Toast.makeText(this, "Posts could not be loaded", Toast.LENGTH_LONG).show()
    }

    // Function to get data from Firestore
    @SuppressLint("NotifyDataSetChanged")
    private fun getData() {
        val postsQuery = firebaseFirestore.collection("Posts").orderBy("date", Query.Direction.DESCENDING)
        postsListener = postsQuery.addSnapshotListener { value, error ->
            if (error != null) {
                showPostsError()
            } else if (value != null) {
                // An unreachable database gives an empty result from the cache instead of an error, so ask the server
                if (value.isEmpty && value.metadata.isFromCache)
                    postsQuery.get(Source.SERVER).addOnFailureListener(this) { showPostsError() }

                // Every snapshot contains all posts, so replace the old ones
                postArraylist.clear()

                for (documentSnapshot in value.documents) {
                    val data = documentSnapshot.data

                    data?.let { it ->
                        val post = Post()
                        post.displayName = it["displayName"].toString()
                        post.email = it["email"].toString()
                        post.comment = it["comment"].toString()
                        post.imageUri = documentSnapshot.getString("imageUrl")?.toUri() // Some posts may not have an image

                        // Convert Timestamp to String
                        it["date"]?.let {
                            val ts = it as Timestamp
                            post.date = java.sql.Timestamp(ts.toDate().time).toString().split(".")[0]
                        }

                        postArraylist.add(post)
                    }
                }

                recyclerView.adapter?.notifyDataSetChanged()
            }
        }
    }
}
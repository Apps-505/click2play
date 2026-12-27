package com.leclaude.click2play.core

import android.app.Application
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
class ProblemReportTest {
    @Test
    fun `the e-mail is filled in, special characters included`() {
        assertThat(ProblemReport.emailUri("Bug & co", "Où ?\nIci"))
            .isEqualTo("mailto:apps505@proton.me?subject=Bug%20%26%20co&body=O%C3%B9%20%3F%0D%0AIci")
    }

    @Test
    fun `the GitHub form opens with the version and the phone`() {
        val uri = Uri.parse(ProblemReport.issueUri("1.2.0", "Google Pixel 8, Android 15"))
        assertThat(uri.host).isEqualTo("github.com")
        assertThat(uri.getQueryParameter("version")).isEqualTo("1.2.0")
        assertThat(uri.getQueryParameter("device")).isEqualTo("Google Pixel 8, Android 15")
    }

    /** Un champ renommé dans le formulaire ne serait plus rempli, sans erreur visible. */
    @Test
    fun `every filled field exists in the GitHub form`() {
        val uri = Uri.parse(ProblemReport.issueUri("1", "2"))
        val form = File("../.github/ISSUE_TEMPLATE", checkNotNull(uri.getQueryParameter("template"))).readText()
        (uri.queryParameterNames - "template").forEach { assertThat(form).contains("id: $it\n") }
    }
}
